package com.example.post.service;

import com.example.post.dto.PostCreateRequest;
import com.example.post.dto.PostListResponse;
import com.example.post.entity.Post;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class PostService {

    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Map<Long, Post> postMap = new ConcurrentHashMap<>();

    public PostService() {
        initMockData();
    }

    private void initMockData() {
        LocalDateTime now = LocalDateTime.now();
        postMap.put(1L, new Post(1L, 1L, "今日份穿搭分享",
                "今天尝试了一套全新的春日穿搭，米白色针织开衫搭配高腰阔腿牛仔裤，再配上一双小白鞋，整体风格清新自然又不失温柔气质，出门回头率超高。",
                null, "穿搭,OOTD", "fashion", 1, 128, 23, 56, 0, now, now));
        postMap.put(2L, new Post(2L, 2L, "这个粉底液绝了",
                "最近入手了一款号称干皮救星的粉底液，上脸后妆感清透自然完全不卡粉，持妆八小时基本没有暗沉，遮瑕力也在线，红血丝和浅色痘印都能遮个七八成，强烈推荐给干皮的姐妹们。",
                null, "美妆,粉底", "beauty", 1, 89, 15, 34, 0, now, now));
        postMap.put(3L, new Post(3L, 1L, "三亚旅行攻略",
                "刚从三亚回来整理了一份超详细的五天四夜自由行攻略，涵盖机票酒店选择、景点路线规划、当地美食推荐以及防坑小贴士，人均花费控制在三千以内，适合预算有限又想玩得尽兴的朋友参考。",
                null, "旅行,三亚", "travel", 1, 256, 45, 89, 0, now, now));
        postMap.put(4L, new Post(4L, 3L, "MacBook Pro 深度体验",
                "新款的MacBook Pro到手使用了将近一个月，从日常办公到视频剪辑都深度体验了一番，M系列芯片的性能和能效比确实令人惊叹，续航轻松撑过一整天高强度使用，唯一的槽点可能是接口还是偏少。",
                null, "数码,Apple", "digital", 1, 67, 12, 28, 0, now, now));
        postMap.put(5L, new Post(5L, 2L, "周末brunch推荐",
                "周末约上三五好友去了一家藏在老城区巷子里的宝藏brunch店，班尼迪克蛋的火候掌握得恰到好处，搭配手冲咖啡简直是完美的周末打开方式，环境也很适合拍照打卡发朋友圈。",
                null, "美食,brunch", "food", 1, 45, 8, 19, 0, now, now));
        idGenerator.set(6);
    }

    public Post getPostById(Long id) {
        Post post = postMap.get(id);
        if (post != null) {
            post.setViewCount(post.getViewCount() + 1);
        }
        return post;
    }

    public Post createPost(PostCreateRequest req) {
        Long id = idGenerator.getAndIncrement();
        LocalDateTime now = LocalDateTime.now();
        Post post = new Post();
        post.setId(id);
        post.setUserId(req.getUserId());
        post.setTitle(req.getTitle());
        post.setContent(req.getContent());
        post.setImages(req.getImages());
        post.setTags(req.getTags());
        post.setCategory(req.getCategory());
        post.setStatus(1);
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setCollectCount(0);
        post.setViewCount(0);
        post.setCreateTime(now);
        post.setUpdateTime(now);
        postMap.put(id, post);
        return post;
    }

    public Post updatePost(Long id, PostCreateRequest req) {
        Post post = postMap.get(id);
        if (post == null) {
            return null;
        }
        if (req.getTitle() != null) {
            post.setTitle(req.getTitle());
        }
        if (req.getContent() != null) {
            post.setContent(req.getContent());
        }
        if (req.getImages() != null) {
            post.setImages(req.getImages());
        }
        if (req.getTags() != null) {
            post.setTags(req.getTags());
        }
        if (req.getCategory() != null) {
            post.setCategory(req.getCategory());
        }
        post.setUpdateTime(LocalDateTime.now());
        return post;
    }

    public Map<String, Object> deletePost(Long id) {
        Post post = postMap.get(id);
        if (post != null) {
            post.setStatus(2);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    public PostListResponse listPosts(Long userId, String category, String keyword, int page, int size) {
        List<Post> filtered = postMap.values().stream()
                .filter(p -> userId == null || p.getUserId().equals(userId))
                .filter(p -> category == null || category.isEmpty() || category.equals(p.getCategory()))
                .filter(p -> {
                    if (keyword == null || keyword.isEmpty()) {
                        return true;
                    }
                    String kw = keyword.toLowerCase();
                    return (p.getTitle() != null && p.getTitle().toLowerCase().contains(kw))
                            || (p.getContent() != null && p.getContent().toLowerCase().contains(kw));
                })
                .sorted(Comparator.comparing(Post::getCreateTime).reversed())
                .collect(Collectors.toList());

        int total = filtered.size();
        int fromIndex = (page - 1) * size;
        if (fromIndex >= total) {
            return new PostListResponse(java.util.Collections.emptyList(), total, page, size);
        }
        int toIndex = Math.min(fromIndex + size, total);
        List<Post> records = filtered.subList(fromIndex, toIndex);
        return new PostListResponse(records, total, page, size);
    }

    public Map<String, Object> updateStats(Long id, String field, Integer delta) {
        Post post = postMap.get(id);
        Map<String, Object> result = new HashMap<>();
        if (post == null) {
            result.put("success", false);
            result.put("message", "帖子不存在");
            return result;
        }
        if (field == null || delta == null) {
            result.put("success", false);
            result.put("message", "field和delta不能为空");
            return result;
        }
        switch (field) {
            case "likeCount":
                post.setLikeCount(Math.max(0, post.getLikeCount() + delta));
                break;
            case "commentCount":
                post.setCommentCount(Math.max(0, post.getCommentCount() + delta));
                break;
            case "collectCount":
                post.setCollectCount(Math.max(0, post.getCollectCount() + delta));
                break;
            default:
                result.put("success", false);
                result.put("message", "不支持的统计字段: " + field);
                return result;
        }
        result.put("success", true);
        return result;
    }
}
