package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("reader")
public class Reader {
    @TableId
    private String readerCardNo;
    private String readerName;
    private String gender;
    private String department;
    private String phone;
    private String idCardNo;
    private Long readerTypeId;
    private LocalDate issueDate;
    private LocalDate expireDate;
    private String readerStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
