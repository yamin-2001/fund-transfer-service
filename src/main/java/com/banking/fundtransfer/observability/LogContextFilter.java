package com.banking.fundtransfer.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adds the user id (set by the gateway) and the transfer id (from the URL) to the log lines of a request. */
@Component
public class LogContextFilter extends OncePerRequestFilter {

    private static final Pattern TRANSFER_ID = Pattern.compile("/api/transfers/(TXN-[A-Za-z0-9]{1,40})");
    private static final Pattern USER_ID = Pattern.compile("\\d{1,18}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // Only digits and a fixed transfer id format are accepted, so nobody can put text into the log context.
        String userId = request.getHeader("X-User-Id");
        if (userId != null && USER_ID.matcher(userId).matches()) {
            MDC.put("userId", userId);
        }

        Matcher transfer = TRANSFER_ID.matcher(request.getRequestURI());
        if (transfer.find()) {
            MDC.put("transferId", transfer.group(1));
        }

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("userId");
            MDC.remove("transferId");
        }
    }
}