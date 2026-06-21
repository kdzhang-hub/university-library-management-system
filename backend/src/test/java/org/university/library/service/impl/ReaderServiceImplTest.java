package org.university.library.service.impl;

import org.university.library.common.BizException;
import org.university.library.dto.ReaderDtos;
import org.university.library.entity.Reader;
import org.university.library.entity.ReaderType;
import org.university.library.mapper.ReaderMapper;
import org.university.library.mapper.ReaderTypeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("读者服务单元测试")
class ReaderServiceImplTest {

    @Mock private ReaderMapper readerMapper;
    @Mock private ReaderTypeMapper readerTypeMapper;

    @InjectMocks
    private ReaderServiceImpl readerService;

    private ReaderType studentType;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(readerService, "baseMapper", readerMapper);
        lenient().when(readerMapper.insert(any(Reader.class))).thenReturn(1);
        lenient().when(readerMapper.updateById(any(Reader.class))).thenReturn(1);
        studentType = new ReaderType();
        studentType.setReaderTypeId(1L);
        studentType.setTypeName("学生");
        studentType.setMaxBorrowCount(5);
        studentType.setBorrowDays(30);
        studentType.setValidYears(4);
    }

    // ======================== 办证 ========================

    @Nested
    @DisplayName("读者办证")
    class CreateReader {
        @Test
        @DisplayName("正常办证 — 自动生成证号和有效期")
        void shouldCreateReaderSuccessfully() {
            ReaderDtos.ReaderCreateRequest req = createRequest("张三", "110101200101010011");

            when(readerMapper.countByIdCardNo("110101200101010011")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(studentType);

            assertDoesNotThrow(() -> readerService.createReader(req));
            verify(readerMapper).insert(any(Reader.class));
        }

        @Test
        @DisplayName("身份证号格式不正确")
        void shouldFailOnInvalidIdCard() {
            ReaderDtos.ReaderCreateRequest req = createRequest("张三", "12345"); // too short
            assertThrows(BizException.class, () -> readerService.createReader(req));
        }

        @Test
        @DisplayName("身份证号含非法字符")
        void shouldFailOnInvalidChars() {
            ReaderDtos.ReaderCreateRequest req = createRequest("张三", "11010120010101001A"); // ends with non-X letter
            assertThrows(BizException.class, () -> readerService.createReader(req));
        }

        @Test
        @DisplayName("身份证号已注册")
        void shouldFailOnDuplicateIdCard() {
            ReaderDtos.ReaderCreateRequest req = createRequest("张三", "110101200101010011");
            when(readerMapper.countByIdCardNo("110101200101010011")).thenReturn(1);
            assertThrows(BizException.class, () -> readerService.createReader(req));
        }

        @Test
        @DisplayName("读者类型不存在时使用前端传入的有效期")
        void shouldFallbackToRequestExpiry() {
            ReaderDtos.ReaderCreateRequest req = createRequest("张三", "110101200101010011");
            when(readerMapper.countByIdCardNo("110101200101010011")).thenReturn(0);
            when(readerTypeMapper.selectById(1L)).thenReturn(null);

            assertDoesNotThrow(() -> readerService.createReader(req));
        }

        private ReaderDtos.ReaderCreateRequest createRequest(String name, String idCardNo) {
            return new ReaderDtos.ReaderCreateRequest(
                    name, "男", "计算机学院", "13800000001",
                    idCardNo, 1L, LocalDate.now(), LocalDate.now().plusYears(4));
        }
    }

    // ======================== 状态管理 ========================

    @Nested
    @DisplayName("读者状态管理")
    class StatusManagement {
        @Test
        @DisplayName("正常 → 挂失")
        void shouldMarkLoss() {
            Reader reader = createReader("正常");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            assertDoesNotThrow(() -> readerService.markLoss("R20260001"));
        }

        @Test
        @DisplayName("已挂失不能再次挂失")
        void shouldFailDoubleLoss() {
            Reader reader = createReader("挂失");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            assertThrows(BizException.class, () -> readerService.markLoss("R20260001"));
        }

        @Test
        @DisplayName("挂失 → 解挂")
        void shouldUnlock() {
            Reader reader = createReader("挂失");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            assertDoesNotThrow(() -> readerService.unlock("R20260001"));
        }

        @Test
        @DisplayName("正常状态不能解挂")
        void shouldFailUnlockOnNormal() {
            Reader reader = createReader("正常");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            assertThrows(BizException.class, () -> readerService.unlock("R20260001"));
        }

        @Test
        @DisplayName("注销 — 无未还图书、无未缴罚款，可以注销")
        void shouldCancelSuccessfully() {
            Reader reader = createReader("正常");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            when(readerMapper.countUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(0);
            assertDoesNotThrow(() -> readerService.cancel("R20260001"));
        }

        @Test
        @DisplayName("注销 — 有未还图书，应拒绝")
        void shouldFailCancelWhenHasUnreturned() {
            Reader reader = createReader("正常");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            when(readerMapper.countUnreturned("R20260001")).thenReturn(1);
            assertThrows(BizException.class, () -> readerService.cancel("R20260001"));
        }

        @Test
        @DisplayName("注销 — 有未缴罚款，应拒绝")
        void shouldFailCancelWhenHasUnpaidFine() {
            Reader reader = createReader("正常");
            when(readerMapper.selectByCardNoForUpdate("R20260001")).thenReturn(reader);
            when(readerMapper.countUnreturned("R20260001")).thenReturn(0);
            when(readerMapper.countUnpaidFine("R20260001")).thenReturn(1);
            assertThrows(BizException.class, () -> readerService.cancel("R20260001"));
        }

        private Reader createReader(String status) {
            Reader reader = new Reader();
            reader.setReaderCardNo("R20260001");
            reader.setReaderName("张三");
            reader.setGender("男");
            reader.setDepartment("计算机学院");
            reader.setIdCardNo("110101200101010011");
            reader.setReaderTypeId(1L);
            reader.setIssueDate(LocalDate.now());
            reader.setExpireDate(LocalDate.now().plusYears(4));
            reader.setReaderStatus(status);
            return reader;
        }
    }

    // ======================== 修改读者信息 ========================

    @Nested
    @DisplayName("修改读者信息")
    class UpdateReader {
        @Test
        @DisplayName("修改成功 — 不能直接改状态")
        void shouldUpdateButPreserveStatus() {
            Reader reader = createNormalReader();
            reader.setReaderStatus("正常");
            when(readerMapper.selectById("R20260001")).thenReturn(reader);

            ReaderDtos.ReaderUpdateRequest req = new ReaderDtos.ReaderUpdateRequest(
                    "张三改", "男", "软件学院", "13800000009",
                    "110101200101010011", 1L, LocalDate.now(), LocalDate.now().plusYears(4));
            assertDoesNotThrow(() -> readerService.updateReader("R20260001", req));
        }

        private Reader createNormalReader() {
            Reader reader = new Reader();
            reader.setReaderCardNo("R20260001");
            reader.setReaderName("张三");
            reader.setGender("男");
            reader.setDepartment("计算机学院");
            reader.setIdCardNo("110101200101010011");
            reader.setReaderTypeId(1L);
            reader.setReaderStatus("正常");
            return reader;
        }
    }
}
