package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("borrow")
public class Borrow {
    @TableId(type = IdType.AUTO)
    private Long borrowId;
    private String readerCardNo;
    private String isbn;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate actualReturnDate;
    private Integer renewCount;
    private String borrowStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
