package senadev.usermanagement.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateUserRequest {
    private String fullName;
    private String userName;
    private String password;
    private String email;
    private Long roleId;
}