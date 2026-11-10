package org.ru.rest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.ru.handler.ErrorResponseInfo;
import org.ru.model.dto.*;
import org.ru.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
@SecurityRequirement(name = "JwtBearer")
@Tag(name = "Операции с учетными записями пользователей",
        description = "Эндпоинты для управления учетными записями пользователей")
public class UserController {

    private final UserService userService;

    @PostMapping
    @Operation(summary = "Создание пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Успешное создание",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserFullInfoDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<UserFullInfoDto> saveUser(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные пользователя для создания", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserCreateRequestDto.class),
                            examples = @ExampleObject(value = "{ \"email\": \"ex_user@mail.ru\", " +
                                    "\"username\": \"Bob Bobov\", " +
                                    "\"password\": \"qwerty123\"," +
                                    "\"roles\": [\"ROLE_USER\"] }")))
            @Valid @RequestBody UserCreateRequestDto userInfo) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userService.signUpUser(userInfo.username(), userInfo.email(), userInfo.password(), userInfo.roles()));
    }

    @PatchMapping
    @Operation(summary = "Частичное обновление пользователя")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Успешное обновление",
                    content = {@Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserFullInfoDto.class))}),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "404", description = "Указанный пользователь не найден",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public ResponseEntity<UserFullInfoDto> patchUser(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные пользователя для обновления", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserPatchRequestDto.class),
                            examples = @ExampleObject(value = "{ \"email\": \"ex_user@mail.ru\", " +
                                    "\"username\": \"Bob Bobov\", " +
                                    "\"password\": \"qwerty123\"," +
                                    "\"roles\": [\"ROLE_USER\"] }")))
            @Valid @RequestBody UserPatchRequestDto userInfo) {
        return ResponseEntity.ok(userService.updateUser(userInfo)
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удаление пользователя по идентификатору")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Успешное удаление"),
            @ApiResponse(responseCode = "400", description = "Ошибка в запросе, некорректные данные",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "403", description = "Недостаточно полномочий",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class))),
            @ApiResponse(responseCode = "500", description = "Ошибка на стороне сервера",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponseInfo.class)))
    })
    public void deleteUserById(@NonNull @Min(1) @PathVariable(name = "id") Long id) {
        userService.deleteUserById(id);
    }
}
