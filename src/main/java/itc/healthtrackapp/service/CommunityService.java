package itc.healthtrackapp.service;

import itc.healthtrackapp.model.CommunityPost;
import itc.healthtrackapp.model.Role;

import java.io.IOException;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CommunityService {
    private final FirestoreService firestore = new FirestoreService();

    public CommunityPost publish(AuthSession session, String category, String content) throws IOException, InterruptedException {
        CommunityPost post = new CommunityPost();
        post.setAuthorUid(session.uid());
        post.setAuthorName(session.profile().getNombre());
        post.setAuthorRole(session.profile().getRol());
        post.setCategory(category == null || category.isBlank() ? "General" : category);
        post.setContent(content);
        post.setCreatedAt(Instant.now());

        String id = firestore.addDocument("communityPosts", toFields(post), session.idToken());
        post.setId(id);
        return post;
    }

    public List<CommunityPost> list(AuthSession session) throws IOException, InterruptedException {
        return firestore.listDocuments("communityPosts", session.idToken()).stream()
                .map(doc -> fromFields(doc.id(), doc.fields()))
                .sorted(Comparator.comparing(CommunityPost::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private static Map<String, Object> toFields(CommunityPost post) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("authorUid", post.getAuthorUid());
        fields.put("authorName", post.getAuthorName());
        fields.put("authorRole", post.getAuthorRole().value());
        fields.put("category", post.getCategory());
        fields.put("content", post.getContent());
        fields.put("createdAt", post.getCreatedAt());
        return fields;
    }

    private static CommunityPost fromFields(String id, Map<String, Object> fields) {
        CommunityPost post = new CommunityPost();
        post.setId(id);
        post.setAuthorUid(UserService.string(fields, "authorUid"));
        post.setAuthorName(UserService.string(fields, "authorName"));
        post.setAuthorRole(Role.fromValue(UserService.string(fields, "authorRole")));
        post.setCategory(UserService.string(fields, "category"));
        post.setContent(UserService.string(fields, "content"));
        post.setCreatedAt(UserService.instant(fields, "createdAt"));
        return post;
    }
}
