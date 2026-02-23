package senadev.usermanagement.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdatePasswordRequest {

    @NotBlank(message = "Password lama tidak boleh kosong")
    @Size(min = 8, max = 100, message = "Password harus 8-100 karakter")
    private String oldPassword;

    @NotBlank(message = "Password baru tidak boleh kosong")
    @Size(min = 8, max = 100, message = "Password baru harus 8-100 karakter")
    private String newPassword;
}