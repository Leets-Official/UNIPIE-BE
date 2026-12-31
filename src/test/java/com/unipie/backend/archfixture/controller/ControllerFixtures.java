package com.unipie.backend.archfixture.controller;

import com.unipie.backend.archfixture.entity.EntityFixtures.ValidEntity;
import com.unipie.backend.error.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

public final class ControllerFixtures {
    private static final String API_V1 = "/api/v1";
    private static final String ITEMS_PATH = "/api/v1/items";
    private static final String TAG_NAME = "샘플";

    private ControllerFixtures() {}

    @Tag(name = TAG_NAME)
    @RestController
    @RequestMapping(API_V1)
    public static class SampleController {
        @Operation(summary = "조회")
        @GetMapping("/meeting-polls/{pollId}/availabilities/me")
        public void details() {}

        @Operation(summary = "생성")
        @PostMapping
        public void create() {}

        String helperNotAnEndpoint() {
            return "helper";
        }
    }

    @RestController
    @RequestMapping(path = "/api/v1/team-rooms/{teamRoomId}/calendar-events")
    public static class PathAttributeController {
        @GetMapping
        public void list() {}
    }

    @RestController
    public static class SampleEndpoint {}

    @RestController
    public static class MissingRequestMappingController {
        @GetMapping(ITEMS_PATH)
        public void list() {}
    }

    @RestController
    @RequestMapping("/v1/items")
    public static class NonApiV1Controller {
        @GetMapping
        public void list() {}
    }

    @RestController
    @RequestMapping("/api/v1/teamRooms")
    public static class CamelCaseClassPathController {}

    @RestController
    @RequestMapping("/api/v1/team_rooms")
    public static class SnakeCaseClassPathController {}

    @RestController
    @RequestMapping("/api/v1/team-rooms/")
    public static class TrailingSlashClassPathController {}

    @RestController
    @RequestMapping(API_V1)
    public static class CamelCaseMethodPathController {
        @GetMapping("/meetingPolls/{pollId}")
        public void details() {}
    }

    @RestController
    @RequestMapping(API_V1)
    public static class InvalidPathVariableController {
        @GetMapping("/meeting-polls/{poll_id}")
        public void details() {}
    }

    @RestController
    @RequestMapping(API_V1)
    public static class MissingLeadingSlashMethodPathController {
        @GetMapping("meeting-polls")
        public void list() {}
    }

    @RestController
    @RequestMapping(API_V1)
    public static class TrailingSlashMethodPathController {
        @GetMapping("/meeting-polls/")
        public void list() {}
    }

    @RestController
    @RequestMapping(ITEMS_PATH)
    public static class MissingTagController {
        @Operation(summary = "목록")
        @GetMapping
        public void list() {}
    }

    @Tag(name = TAG_NAME)
    @RestController
    @RequestMapping(ITEMS_PATH)
    public static class MissingOperationController {
        @GetMapping
        public void list() {}
    }

    public record SafeStatusResponse(ValidEntity.Status status) {}

    @Tag(name = TAG_NAME)
    @RestController
    @RequestMapping(ITEMS_PATH)
    public static class SafeDtoController {
        @Operation(summary = "상태 조회")
        @GetMapping
        public ApiResponse<SafeStatusResponse> status() {
            return ApiResponse.ok(new SafeStatusResponse(ValidEntity.Status.OPEN));
        }
    }

    @Tag(name = TAG_NAME)
    @RestController
    @RequestMapping(ITEMS_PATH)
    public static class DirectEntityReturnController {
        @Operation(summary = "직접 반환")
        @GetMapping
        public ValidEntity direct() {
            return null;
        }
    }

    @Tag(name = TAG_NAME)
    @RestController
    @RequestMapping(ITEMS_PATH)
    public static class GenericEntityReturnController {
        @Operation(summary = "제네릭 반환")
        @GetMapping
        public ResponseEntity<ApiResponse<List<ValidEntity>>> wrapped() {
            return ResponseEntity.ok(ApiResponse.ok(List.of()));
        }
    }

    @Tag(name = TAG_NAME)
    @RestController
    @RequestMapping(ITEMS_PATH)
    public static class EntityParameterController {
        @Operation(summary = "파라미터 수신")
        @PostMapping
        public void accept(@RequestBody ValidEntity entity) {}
    }
}
