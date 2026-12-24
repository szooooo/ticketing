package org.mysite.ticketing.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest (
    @NotBlank(message = "이메일을 입력해 주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 100)
    String email,

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,20}$",
            message = "비밀번호는 8~20자, 영문과 숫자를 포함해야 합니다.")
    String password,

    @NotBlank(message = "이름을 입력해 주세요.")
    @Size(max = 30)
    String name,

    @Size(max = 20)
    String phone
) {

}





