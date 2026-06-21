package org.university.library.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("location")
public class Location {
    @TableId(type = IdType.AUTO)
    private Long locationId;
    private String areaName;
    private String shelfNo;
    private String layerDesc;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
