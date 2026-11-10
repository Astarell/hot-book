package org.ru.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.handler.ErrorResponseInfo;
import org.ru.model.dto.AuthInfoDto;
import org.ru.model.dto.UserRegisterRequestDto;
import org.ru.model.dto.UserAuthRequestDto;
import org.ru.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Validated
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@Tag(name = "Аутентификация и регистрация", description = "Эндпоинты для аутентификации и регистрации")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Регистрация пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешная регистрация",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthInfoDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<AuthInfoDto> signUp(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные пользователя", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserRegisterRequestDto.class),
                            examples = @ExampleObject(value = "{ \"email\": \"ex_user@mail.ru\", " +
                                    "\"username\": \"Bob Bobov\", " +
                                    "\"password\": \"qwerty123\" }")))
            @Valid @RequestBody UserRegisterRequestDto userInfo) {
        return ResponseEntity.ok(authService.registerUser(userInfo));
    }

    @PostMapping("/auth")
    @Operation(summary = "Аутентификация пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешная аутентификация",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthInfoDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Указанный пользователь не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<AuthInfoDto> signIn(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные пользователя", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserAuthRequestDto.class),
                            examples = @ExampleObject(value = "{ \"email\": \"ex_user@mail.ru\", " +
                                    "\"password\": \"qwerty123\" }")))
            @Valid @RequestBody UserAuthRequestDto userInfo) {
        return ResponseEntity.ok(new AuthInfoDto("Успешная аутентификация",
                authService.authenticateAndGetToken(userInfo.email(), userInfo.password())));
    }
}
