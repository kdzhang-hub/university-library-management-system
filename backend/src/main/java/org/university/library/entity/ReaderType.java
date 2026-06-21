package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("reader_type")
public class ReaderType {
    @TableId(type = IdType.AUTO)
    private Long readerTypeId;
    private String typeName;
    private Integer maxBorrowCount;
    private Integer borrowDays;
    private Integer validYears;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
