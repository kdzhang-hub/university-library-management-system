package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("book_category")
public class BookCategory {
    private String isbn;
    private Long categoryId;
    private LocalDateTime createdAt;
}
