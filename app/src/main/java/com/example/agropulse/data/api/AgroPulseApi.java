package com.example.agropulse.data.api;

import com.example.agropulse.data.api.dto.AdminUserDto;
import com.example.agropulse.data.api.dto.AuditRecordDto;
import com.example.agropulse.data.api.dto.AuthResponseDto;
import com.example.agropulse.data.api.dto.CreateUserRequestDto;
import com.example.agropulse.data.api.dto.CropDto;
import com.example.agropulse.data.api.dto.CropRequestDto;
import com.example.agropulse.data.api.dto.FieldDto;
import com.example.agropulse.data.api.dto.FieldRequestDto;
import com.example.agropulse.data.api.dto.ForecastRequestDto;
import com.example.agropulse.data.api.dto.ForecastResponseDto;
import com.example.agropulse.data.api.dto.LatestForecastDto;
import com.example.agropulse.data.api.dto.LoginRequestDto;
import com.example.agropulse.data.api.dto.ObservationRequestDto;
import com.example.agropulse.data.api.dto.ObservationResponseDto;
import com.example.agropulse.data.api.dto.OperationRequestDto;
import com.example.agropulse.data.api.dto.OperationResponseDto;
import com.example.agropulse.data.api.dto.ReportRequestDto;
import com.example.agropulse.data.api.dto.ReportResponseDto;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** REST-контракт бэкенда AgroPulse (база {@code /v1/}). */
public interface AgroPulseApi {

    @POST("v1/auth/login")
    Call<AuthResponseDto> login(@Body LoginRequestDto body);

    @GET("v1/fields")
    Call<List<FieldDto>> getFields();

    @POST("v1/fields")
    Call<FieldDto> createField(@Body FieldRequestDto body);

    @PATCH("v1/fields/{id}")
    Call<FieldDto> updateField(@Path("id") String id, @Body FieldRequestDto body);

    @DELETE("v1/fields/{id}")
    Call<Void> deleteField(@Path("id") String id);

    @POST("v1/fields/{fieldId}/forecasts")
    Call<ForecastResponseDto> createForecast(@Path("fieldId") String fieldId, @Body ForecastRequestDto body);

    @GET("v1/forecasts/latest")
    Call<LatestForecastDto> getLatestForecast();

    @GET("v1/fields/{fieldId}/forecasts")
    Call<List<ForecastResponseDto>> getForecasts(@Path("fieldId") String fieldId);

    @GET("v1/crops/{cropId}/logo")
    Call<ResponseBody> getCropLogo(@Path("cropId") String cropId);

    // --- Погода (OpenWeatherMap + ФАР) ---

    @GET("v1/weather")
    Call<com.example.agropulse.data.api.dto.FieldWeatherDto> getWeather();

    @GET("v1/fields/{fieldId}/weather")
    Call<com.example.agropulse.data.api.dto.FieldWeatherDto> getFieldWeather(@Path("fieldId") String fieldId);

    // --- Администрирование ---

    @GET("v1/admin/users")
    Call<List<AdminUserDto>> getAdminUsers();

    @POST("v1/admin/users")
    Call<AdminUserDto> createUser(@Body CreateUserRequestDto body);

    @POST("v1/admin/users/{id}/block")
    Call<AdminUserDto> blockUser(@Path("id") String id);

    @POST("v1/admin/users/{id}/unblock")
    Call<AdminUserDto> unblockUser(@Path("id") String id);

    @DELETE("v1/admin/users/{id}")
    Call<Void> deleteUser(@Path("id") String id);

    @GET("v1/admin/audit")
    Call<List<AuditRecordDto>> getAudit();

    // --- Наблюдения ---

    @GET("v1/fields/{fieldId}/observations")
    Call<List<ObservationResponseDto>> getObservations(@Path("fieldId") String fieldId);

    @POST("v1/fields/{fieldId}/observations")
    Call<ObservationResponseDto> createObservation(
            @Path("fieldId") String fieldId, @Body ObservationRequestDto body);

    // --- Агротехнические мероприятия ---

    @GET("v1/fields/{fieldId}/operations")
    Call<List<OperationResponseDto>> getOperations(@Path("fieldId") String fieldId);

    @POST("v1/fields/{fieldId}/operations")
    Call<OperationResponseDto> createOperation(
            @Path("fieldId") String fieldId, @Body OperationRequestDto body);

    // --- Отчёты ---

    @POST("v1/fields/{fieldId}/reports")
    Call<ReportResponseDto> createReport(@Path("fieldId") String fieldId, @Body ReportRequestDto body);

    @GET("v1/reports")
    Call<List<ReportResponseDto>> getReports();

    @GET("v1/reports/{id}/content")
    Call<com.example.agropulse.data.api.dto.ReportContentDto> getReportContent(@Path("id") String id);

    @GET("v1/reports/{id}/export")
    Call<ResponseBody> exportReport(@Path("id") String id);

    // --- Справочник культур ---

    @GET("v1/crops")
    Call<List<CropDto>> getCrops();

    @POST("v1/crops")
    Call<CropDto> createCrop(@Body CropRequestDto body);

    @PATCH("v1/crops/{id}")
    Call<CropDto> updateCrop(@Path("id") String id, @Body CropRequestDto body);

    @DELETE("v1/crops/{id}")
    Call<Void> deleteCrop(@Path("id") String id);
}
