package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("book_publisher")
public class BookPublisher {
    private String isbn;
    private Long publisherId;
    private LocalDateTime createdAt;
}
