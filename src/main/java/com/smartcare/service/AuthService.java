package com.smartcare.service;

import com.smartcare.dto.LoginRequest;
import com.smartcare.dto.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
