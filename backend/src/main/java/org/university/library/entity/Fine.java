package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fine")
public class Fine {
    @TableId(type = IdType.AUTO)
    private Long fineId;
    private Long borrowId;
    private Integer overdueDays;
    private BigDecimal fineAmount;
    private BigDecimal paidAmount;
    private String paymentStatus;
    private LocalDate paidDate;
    private String paymentMethod;
    private Long collectorUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
