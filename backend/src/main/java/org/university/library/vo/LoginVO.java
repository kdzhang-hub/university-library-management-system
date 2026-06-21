package org.university.library.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class LoginVO {
    @JsonIgnore
    private String token;
    private Long userId;
    private String username;
    private String roleName;
    private List<String> permissions;
    private String linkedReaderCardNo;
    private Long expiresInSeconds;
    private Boolean mustChangePassword;
}