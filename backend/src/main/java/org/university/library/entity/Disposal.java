package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("disposal")
public class Disposal {
    @TableId(type = IdType.AUTO)
    private Long disposalId;
    private String isbn;
    private Integer disposalCount;
    private String disposalReason;
    private Long operatorUserId;
    private LocalDate disposalDate;
    private LocalDateTime createdAt;
}
