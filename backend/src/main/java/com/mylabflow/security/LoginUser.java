package com.mylabflow.security;

public record LoginUser(Long id, String username, String realName, int role) {
}