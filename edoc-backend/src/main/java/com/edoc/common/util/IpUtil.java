package com.edoc.common.util;

import cn.hutool.extra.servlet.JakartaServletUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class IpUtil {
    public String getClientIp(HttpServletRequest request) {
        return JakartaServletUtil.getClientIP(request);
    }
}
