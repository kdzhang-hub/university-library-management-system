package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("book")
public class Book {
    @TableId
    private String isbn;
    private String title;
    private String author;
    private BigDecimal price;
    private LocalDate publishDate;
    private Integer collectionCount;
    private Integer availableCount;
    private Long locationId;
    private String bookStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
