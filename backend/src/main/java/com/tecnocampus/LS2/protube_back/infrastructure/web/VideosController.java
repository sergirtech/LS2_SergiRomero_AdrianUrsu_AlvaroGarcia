package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.DeleteVideoUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.EditVideoUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.GetVideoUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListMyVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.ListVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RecordViewUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.SearchVideosUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.UploadVideoUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.UploadVideoUseCase.UploadVideoCommand;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoStorageException;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import com.tecnocampus.LS2.protube_back.infrastructure.config.OpenApiConfig;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.VideoDetailResponse;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.VideoPageResponse;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.VideoUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.List;

/** Catalog, search, upload, edit and delete of videos (US-04 to US-08), and view counting (US-11). */
@RestController
@RequestMapping("/api/videos")
@Tag(name = "Videos", description = "Catalog, search, video details, upload, edit, delete and views")
public class VideosController {

    private final ListVideosUseCase listVideosUseCase;
    private final SearchVideosUseCase searchVideosUseCase;
    private final GetVideoUseCase getVideoUseCase;
    private final ListMyVideosUseCase listMyVideosUseCase;
    private final UploadVideoUseCase uploadVideoUseCase;
    private final EditVideoUseCase editVideoUseCase;
    private final DeleteVideoUseCase deleteVideoUseCase;
    private final RecordViewUseCase recordViewUseCase;

    public VideosController(ListVideosUseCase listVideosUseCase, SearchVideosUseCase searchVideosUseCase,
                            GetVideoUseCase getVideoUseCase,
                            ListMyVideosUseCase listMyVideosUseCase, UploadVideoUseCase uploadVideoUseCase,
                            EditVideoUseCase editVideoUseCase, DeleteVideoUseCase deleteVideoUseCase,
                            RecordViewUseCase recordViewUseCase) {
        this.listVideosUseCase = listVideosUseCase;
        this.searchVideosUseCase = searchVideosUseCase;
        this.getVideoUseCase = getVideoUseCase;
        this.listMyVideosUseCase = listMyVideosUseCase;
        this.uploadVideoUseCase = uploadVideoUseCase;
        this.editVideoUseCase = editVideoUseCase;
        this.deleteVideoUseCase = deleteVideoUseCase;
        this.recordViewUseCase = recordViewUseCase;
    }

    /** The catalog, or with {@code q} the videos matching it, most relevant first (US-08). Public. */
    @GetMapping
    @Operation(summary = "List or search videos",
            description = "Without `q`: the catalog in pages. With `q`: videos whose title, description, tags, "
                    + "category or channel contain every word, most relevant first. Public.")
    @ApiResponse(responseCode = "200", description = "A page of videos")
    public VideoPageResponse listVideos(
            @Parameter(description = "Search text (up to 8 words / 100 characters). Blank returns the catalog.")
            @RequestParam(required = false) String q,
            @Parameter(description = "Page number, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (clamped by the server)")
            @RequestParam(defaultValue = "" + ListVideosUseCase.DEFAULT_PAGE_SIZE) int size) {
        if (q == null) {
            return VideoPageResponse.from(listVideosUseCase.listVideos(page, size));
        }
        return VideoPageResponse.from(searchVideosUseCase.searchVideos(q, page, size));
    }

    /** Videos the signed-in user uploaded, newest first. Needs a session (SecurityConfig). */
    @GetMapping("/mine")
    @Operation(summary = "My uploaded videos", description = "Videos uploaded by the signed-in user, newest first.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "A page of the user's videos")
    @ApiResponse(responseCode = "401", description = "No session")
    public VideoPageResponse listMyVideos(
            Authentication authentication,
            @Parameter(description = "Page number, from 0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size (clamped by the server)")
            @RequestParam(defaultValue = "" + ListVideosUseCase.DEFAULT_PAGE_SIZE) int size) {
        return VideoPageResponse.from(listMyVideosUseCase.listMyVideos(authentication.getName(), page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Video details",
            description = "Title, channel, description, category, tags and the files to play it. Public.")
    @ApiResponse(responseCode = "200", description = "The video")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public VideoDetailResponse getVideo(@PathVariable Long id) {
        return VideoDetailResponse.from(getVideoUseCase.getVideo(id));
    }

    // "tags" may come as repeated fields or as one comma-separated value: Spring turns both into a list.
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a video",
            description = "Multipart form with the MP4 file (up to 100 MB) and its metadata. The signed-in user "
                    + "becomes the owner. The `Location` header points to the new video.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "201", description = "Video uploaded")
    @ApiResponse(responseCode = "400", description = "Missing title or file, invalid metadata or not an MP4 file")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "413", description = "The file is bigger than 100 MB")
    @ApiResponse(responseCode = "500", description = "The file could not be saved")
    public ResponseEntity<VideoDetailResponse> uploadVideo(
            Authentication authentication,
            @Parameter(description = "Title (required, up to 150 characters)") @RequestParam String title,
            @Parameter(description = "Description (optional)") @RequestParam(defaultValue = "") String description,
            @Parameter(description = "Tags: repeated fields or one comma-separated value (up to 10, 30 characters "
                    + "each)")
            @RequestParam(required = false) List<String> tags,
            @Parameter(description = "Category, up to 50 characters (the frontend offers Music, Gaming, Education, "
                    + "Entertainment, Sports, News, Other)")
            @RequestParam(required = false) String category,
            @Parameter(description = "The MP4 video file") @RequestParam MultipartFile file) {
        try (InputStream content = file.getInputStream()) {
            Video video = uploadVideoUseCase.upload(authentication.getName(), new UploadVideoCommand(title,
                    description, tags, category, file.getOriginalFilename(), file.getSize(), content));
            return ResponseEntity.created(URI.create("/api/videos/" + video.id()))
                    .body(VideoDetailResponse.from(video));
        } catch (IOException e) {
            throw new VideoStorageException("Could not read the uploaded file", e);
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit a video's metadata", description = "Title, description, tags and category. Owner only.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "The updated video")
    @ApiResponse(responseCode = "400", description = "Invalid metadata")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "403", description = "The video belongs to another user")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public VideoDetailResponse editVideo(Authentication authentication, @PathVariable Long id,
                                         @RequestBody VideoUpdateRequest body) {
        return VideoDetailResponse.from(editVideoUseCase.edit(authentication.getName(), id, body.title(),
                body.description(), body.tags(), body.category()));
    }

    /** One view of the video (US-11): the watch page sends it when it opens. Public, like watching. */
    @PostMapping("/{id}/views")
    @Operation(summary = "Count a view",
            description = "The watch page sends it when a video opens. Public, so visitors' views count too.")
    @ApiResponse(responseCode = "204", description = "View counted")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public ResponseEntity<Void> recordView(@PathVariable Long id) {
        recordViewUseCase.recordView(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a video",
            description = "Removes the video, its files and its comments. Owner only.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "204", description = "Video deleted")
    @ApiResponse(responseCode = "401", description = "No session")
    @ApiResponse(responseCode = "403", description = "The video belongs to another user")
    @ApiResponse(responseCode = "404", description = "No video with that id")
    public ResponseEntity<Void> deleteVideo(Authentication authentication, @PathVariable Long id) {
        deleteVideoUseCase.delete(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }
}
