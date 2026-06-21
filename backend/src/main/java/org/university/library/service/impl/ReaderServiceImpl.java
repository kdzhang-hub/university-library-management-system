package org.university.library.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.common.BizException;
import org.university.library.dto.ReaderDtos;
import org.university.library.entity.Reader;
import org.university.library.entity.ReaderType;
import org.university.library.mapper.ReaderMapper;
import org.university.library.mapper.ReaderTypeMapper;
import org.university.library.service.ReaderService;
import org.university.library.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ReaderServiceImpl extends ServiceImpl<ReaderMapper, Reader> implements ReaderService {
    private final ReaderTypeMapper readerTypeMapper;

    /** 中国大陆身份证号正则：18 位数字，或 17 位数字 + X/x */
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$");
    /** 11 位电话号码正则 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\d{11}$");

    @Override
    public Page<Reader> search(long pageNo, long pageSize, String keyword, String department, String status) {
        LambdaQueryWrapper<Reader> wrapper = new LambdaQueryWrapper<Reader>()
                .and(StringUtils.hasText(keyword), w -> w
                        .like(Reader::getReaderCardNo, keyword)
                        .or()
                        .like(Reader::getReaderName, keyword)
                        .or()
                        .like(Reader::getPhone, keyword))
                .eq(StringUtils.hasText(department), Reader::getDepartment, department)
                .eq(StringUtils.hasText(status), Reader::getReaderStatus, status)
                .orderByDesc(Reader::getCreatedAt);
        return page(new Page<>(pageNo, pageSize), wrapper);
    }

    @Override
    @Transactional
    public void createReader(ReaderDtos.ReaderCreateRequest request) {
        // 校验身份证号格式
        if (!ID_CARD_PATTERN.matcher(request.idCardNo()).matches()) {
            throw new BizException("身份证号格式不正确，请输入 18 位有效身份证号");
        }
        validatePhone(request.phone());
        // 应用层校验身份证号唯一性（数据库也有唯一约束作最后防线）
        if (baseMapper.countByIdCardNo(request.idCardNo()) > 0) {
            throw new BizException("该身份证号已注册，不能重复办证");
        }
        Reader reader = new Reader();
        reader.setReaderCardNo(generateReaderCardNo());
        reader.setReaderName(request.readerName());
        reader.setGender(request.gender());
        reader.setDepartment(request.department());
        reader.setPhone(request.phone());
        reader.setIdCardNo(request.idCardNo());
        reader.setReaderTypeId(request.readerTypeId());
        reader.setIssueDate(request.issueDate());
        // 根据读者类型的 valid_years 自动计算有效期（如前端未传或需要覆盖时）
        ReaderType readerType = readerTypeMapper.selectById(request.readerTypeId());
        if (readerType != null && readerType.getValidYears() != null && readerType.getValidYears() > 0) {
            reader.setExpireDate(request.issueDate().plusYears(readerType.getValidYears()));
        } else {
            reader.setExpireDate(request.expireDate());
        }
        reader.setReaderStatus("正常");
        if (!save(reader)) {
            throw new BizException("读者数据写入失败，请重试");
        }
    }

    @Override
    @Transactional
    public void updateReader(String readerCardNo, ReaderDtos.ReaderUpdateRequest request) {
        Reader reader = getById(readerCardNo);
        if (reader == null) {
            throw new BizException("读者不存在");
        }
        // 校验身份证号格式
        if (!ID_CARD_PATTERN.matcher(request.idCardNo()).matches()) {
            throw new BizException("身份证号格式不正确，请输入 18 位有效身份证号");
        }
        validatePhone(request.phone());
        // 若身份证号发生变更，校验新号未被其他读者占用
        if (!request.idCardNo().equals(reader.getIdCardNo())
                && baseMapper.countByIdCardNo(request.idCardNo()) > 0) {
            throw new BizException("该身份证号已被其他读者注册，不能重复使用");
        }
        reader.setReaderName(request.readerName());
        reader.setGender(request.gender());
        reader.setDepartment(request.department());
        reader.setPhone(request.phone());
        reader.setIdCardNo(request.idCardNo());
        reader.setReaderTypeId(request.readerTypeId());
        reader.setIssueDate(request.issueDate());
        reader.setExpireDate(request.expireDate());
        // 状态变更必须通过专用接口（markLoss / unlock / cancel），
        // ReaderUpdateRequest 中已移除 readerStatus 字段，防止绕过状态机直接修改状态
        if (!updateById(reader)) {
            throw new BizException("读者数据未更新，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void markLoss(String readerCardNo) {
        changeStatus(readerCardNo, "挂失");
    }

    @Override
    @Transactional
    public void unlock(String readerCardNo) {
        changeStatus(readerCardNo, "正常");
    }

    @Override
    @Transactional
    public void cancel(String readerCardNo) {
        Reader reader = baseMapper.selectByCardNoForUpdate(readerCardNo);
        if (reader == null) {
            throw new BizException("读者不存在");
        }
        if (baseMapper.countUnreturned(readerCardNo) > 0) {
            throw new BizException("注销前必须保证无未还图书");
        }
        if (baseMapper.countUnpaidFine(readerCardNo) > 0) {
            throw new BizException("注销前必须保证无未缴罚款");
        }
        reader.setReaderStatus("注销");
        if (!updateById(reader)) {
            throw new BizException("读者数据未更新，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void updateSelfPhone(ReaderDtos.SelfPhoneRequest request) {
        String readerCardNo = SecurityUtil.currentReaderCardNo();
        if (!StringUtils.hasText(readerCardNo)) {
            throw new BizException(403, "当前账户未关联读者");
        }
        Reader reader = getById(readerCardNo);
        if (reader == null) {
            throw new BizException("读者不存在");
        }
        validateRequiredPhone(request.phone());
        reader.setPhone(request.phone());
        if (!updateById(reader)) {
            throw new BizException("读者数据未更新，请刷新后重试");
        }
    }

    private void validatePhone(String phone) {
        if (phone != null && !phone.isBlank() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("电话号码格式不正确，请输入 11 位数字");
        }
    }

    private void validateRequiredPhone(String phone) {
        if (!StringUtils.hasText(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BizException("电话号码格式不正确，请输入 11 位数字");
        }
    }

    private void changeStatus(String readerCardNo, String status) {
        Reader reader = baseMapper.selectByCardNoForUpdate(readerCardNo);
        if (reader == null) {
            throw new BizException("读者不存在");
        }
        String currentStatus = reader.getReaderStatus();
        // 状态机校验
        if ("挂失".equals(status)) {
            if (!"正常".equals(currentStatus)) {
                throw new BizException("仅正常状态的读者可挂失，当前状态：" + currentStatus);
            }
        } else if ("正常".equals(status)) {
            if (!"挂失".equals(currentStatus)) {
                throw new BizException("仅挂失状态的读者可解挂，当前状态：" + currentStatus);
            }
        }
        // "注销" 通过 cancel() 方法处理，不经过此路径
        reader.setReaderStatus(status);
        if (!updateById(reader)) {
            throw new BizException("读者数据未更新，请刷新后重试");
        }
    }

    private String generateReaderCardNo() {
        String prefix = "R" + LocalDate.now().getYear();
        long count = count(new LambdaQueryWrapper<Reader>().likeRight(Reader::getReaderCardNo, prefix));
        String candidate;
        do {
            count++;
            candidate = prefix + String.format("%04d", count);
        } while (getById(candidate) != null);
        return candidate;
    }
}
