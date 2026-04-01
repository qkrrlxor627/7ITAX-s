package com.ssafy.seveniTax.data.model.sms

data class OtpSendResponse(
    val maskedPhone: String,
    val expiresInSeconds: Int
)

data class OtpVerifyRequest(
    val otpCode: String
)

data class OtpVerifyResponse(
    val otpToken: String,
    val expiresInSeconds: Int
)
