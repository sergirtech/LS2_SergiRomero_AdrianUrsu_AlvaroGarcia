package com.tecnocampus.LS2.protube_back.application.service;

import com.tecnocampus.LS2.protube_back.application.port.in.GetMyAnalyticsUseCase;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentLikeRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.CommentRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.UserRepository;
import com.tecnocampus.LS2.protube_back.application.port.out.VideoRepository;
import com.tecnocampus.LS2.protube_back.domain.exception.UserNotFoundException;
import com.tecnocampus.LS2.protube_back.domain.model.ChannelAnalytics;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.domain.model.Video;
import com.tecnocampus.LS2.protube_back.domain.model.VideoStats;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService implements GetMyAnalyticsUseCase {

    private final VideoRepository videoRepository;
    private final CommentRepository commentRepository;
    private final CommentLikeRepository commentLikeRepository;
    private final UserRepository userRepository;

    public AnalyticsService(VideoRepository videoRepository, CommentRepository commentRepository,
                            CommentLikeRepository commentLikeRepository, UserRepository userRepository) {
        this.videoRepository = videoRepository;
        this.commentRepository = commentRepository;
        this.commentLikeRepository = commentLikeRepository;
        this.userRepository = userRepository;
    }

    @Override
    public ChannelAnalytics getMyAnalytics(String ownerEmail) {
        User owner = userRepository.findByEmail(User.normalizeEmail(ownerEmail))
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        List<Video> videos = videoRepository.findAllByOwner(owner.getId());
        if (videos.isEmpty()) {
            return new ChannelAnalytics(List.of());
        }
        // Two grouped queries for all the videos instead of two per video.
        List<Long> ids = videos.stream().map(Video::id).toList();
        Map<Long, Long> comments = commentRepository.countByVideoIds(ids);
        Map<Long, Long> commentLikes = commentLikeRepository.countByVideoIds(ids);
        return new ChannelAnalytics(videos.stream()
                .map(video -> new VideoStats(video.id(), video.fileKey(), video.title(), video.publishedAt(), video.viewCount(),
                        comments.getOrDefault(video.id(), 0L), commentLikes.getOrDefault(video.id(), 0L)))
                .toList());
    }
}
