package senadev.usermanagement.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateUserRequest {

    @NotBlank(message = "Full name tidak boleh kosong")
    @Size(min = 3, max = 100, message = "Full name harus 3-100 karakter")
    private String fullName;

    @NotBlank(message = "Username tidak boleh kosong")
    @Size(min = 3, max = 50, message = "Username harus 3-50 karakter")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username hanya boleh mengandung huruf, angka, titik, garis bawah, dan garis hubung")
    private String userName;

    @NotBlank(message = "Password tidak boleh kosong")
    @Size(min = 8, max = 100, message = "Password minimal 8 karakter dan maksimal 100 karakter")
    private String password;

    @NotBlank(message = "Email tidak boleh kosong")
    @Email(message = "Email harus format yang valid")
    @Size(max = 100, message = "Email maksimal 100 karakter")
    private String email;

    @NotNull(message = "Role ID tidak boleh null")
    @Positive(message = "Role ID harus nilai positif")
    private Long roleId;
}