package com.ssafy.seveniTax.data.remote

import com.ssafy.seveniTax.data.model.common.ApiResponse
import com.ssafy.seveniTax.data.model.sms.OtpSendResponse
import com.ssafy.seveniTax.data.model.sms.OtpVerifyRequest
import com.ssafy.seveniTax.data.model.sms.OtpVerifyResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface SmsApi {

    @POST("sms/send")
    suspend fun sendOtp(): Response<ApiResponse<OtpSendResponse>>

    @POST("sms/verify")
    suspend fun verifyOtp(@Body body: OtpVerifyRequest): Response<ApiResponse<OtpVerifyResponse>>
}
