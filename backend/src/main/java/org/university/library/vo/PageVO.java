package org.university.library.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PageVO<T> {
    private Long total;
    private Long pageNo;
    private Long pageSize;
    private List<T> records;
}
