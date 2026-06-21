package org.university.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.entity.Publisher;

import java.util.Map;

public interface PublisherService extends IService<Publisher> {
    Map<String, Object> contactByIsbn(String isbn);
}
