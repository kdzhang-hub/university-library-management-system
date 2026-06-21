package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("publisher")
public class Publisher {
    @TableId(type = IdType.AUTO)
    private Long publisherId;
    private String publisherName;
    private String orderNo;
    private String phone;
    private String postalCode;
    private String address;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
