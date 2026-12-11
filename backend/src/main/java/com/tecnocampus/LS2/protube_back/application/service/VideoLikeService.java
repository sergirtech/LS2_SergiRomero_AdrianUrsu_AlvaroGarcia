package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.in.LikeVideoUseCase;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.exception.VideoNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.LikeState;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import org.springframework.stereotype.Service;

/**
 * Likes of videos (D29). The count shown is the likes the video brought from the videoGrabber ({@link Video#likeCount()},
 * 0 for uploads) plus the likes given in ProTube, the same way views add up on top of the imported ones.
 */
@Service
public class VideoLikeService implements LikeVideoUseCase {

    private final VideoRepository videoRepository;
    private final VideoLikeRepository likeRepository;
    private final UserRepository userRepository;

    public VideoLikeService(VideoRepository videoRepository, VideoLikeRepository likeRepository,
                            UserRepository userRepository) {
        this.videoRepository = videoRepository;
        this.likeRepository = likeRepository;
        this.userRepository = userRepository;
    }

    @Override
    public LikeState getVideoLikes(Long videoId, String viewerEmail) {
        Video video = getVideo(videoId);
        boolean liked = viewerEmail != null && userRepository.findByEmail(User.normalizeEmail(viewerEmail))
                .map(viewer -> likeRepository.isLikedBy(video.id(), viewer.getId()))
                .orElse(false);
        return new LikeState(totalLikes(video), liked);
    }

    @Override
    public LikeState likeVideo(String userEmail, Long videoId) {
        User user = getUser(userEmail);
        Video video = getVideo(videoId);
        likeRepository.like(video.id(), user.getId());
        return new LikeState(totalLikes(video), true);
    }

    @Override
    public LikeState unlikeVideo(String userEmail, Long videoId) {
        User user = getUser(userEmail);
        Video video = getVideo(videoId);
        likeRepository.unlike(video.id(), user.getId());
        return new LikeState(totalLikes(video), false);
    }

    private long totalLikes(Video video) {
        return video.likeCount() + likeRepository.countByVideoId(video.id());
    }

    private User getUser(String email) {
        return userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new UserNotFoundException("User not found"));
    }

    private Video getVideo(Long videoId) {
        return videoRepository.findById(videoId).orElseThrow(() -> new VideoNotFoundException(videoId));
    }
}
