package org.mysite.ticketing.member.service;

import org.mysite.ticketing.member.dto.LoginResponse;

public record LoginResult (
        LoginResponse response, String refreshToken
){

}
