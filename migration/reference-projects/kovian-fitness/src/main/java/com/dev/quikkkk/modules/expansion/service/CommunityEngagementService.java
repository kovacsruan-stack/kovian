package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CommunityEngagementService {
    private final NamedParameterJdbcTemplate jdbc;

    public CommunityEngagementService(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> feed(UserPrincipal principal, int page, int size) {
        int limit=Math.min(Math.max(size,1),50), offset=Math.max(page,0)*limit;
        String sql = """
            SELECT p.*, u.contact_email AS author_email,
                   (SELECT COUNT(*) FROM community_comments c WHERE c.post_id=p.id) AS comments_count,
                   (SELECT COUNT(*) FROM community_reactions r WHERE r.post_id=p.id) AS reactions_count
            FROM community_posts p JOIN users u ON u.id=p.author_user_id
            WHERE p.visibility='COMMUNITY' OR p.author_user_id=:uid
            ORDER BY p.created_date DESC,p.id DESC LIMIT :limit OFFSET :offset
            """;
        return jdbc.queryForList(sql,new MapSqlParameterSource().addValue("uid",principal.id()).addValue("limit",limit).addValue("offset",offset));
    }

    @Transactional
    public Map<String,Object> comment(UserPrincipal p,String postId,String content) {
        if(content==null || content.isBlank() || content.length()>2000) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        ensurePostVisible(p,postId);
        String id=UUID.randomUUID().toString();
        return jdbc.queryForMap("""
            INSERT INTO community_comments(id,post_id,author_user_id,content)
            VALUES(:id,:post,:uid,:content) RETURNING *
            """,Map.of("id",id,"post",postId,"uid",p.id(),"content",content.trim()));
    }

    @Transactional
    public Map<String,Object> react(UserPrincipal p,String postId,String reactionType) {
        ensurePostVisible(p,postId);
        String type=(reactionType==null||reactionType.isBlank())?"LIKE":reactionType.trim().toUpperCase(Locale.ROOT);
        if(type.length()>30) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        jdbc.update("""
            INSERT INTO community_reactions(id,post_id,user_id,reaction_type)
            VALUES(:id,:post,:uid,:type)
            ON CONFLICT (post_id,user_id,reaction_type) DO NOTHING
            """,Map.of("id",UUID.randomUUID().toString(),"post",postId,"uid",p.id(),"type",type));
        return jdbc.queryForMap("""
            SELECT COUNT(*) AS reactions_count FROM community_reactions
            WHERE post_id=:post
            """,Map.of("post",postId));
    }

    @Transactional
    public Map<String,Object> joinChallenge(UserPrincipal p,String challengeId) {
        String clientId=clientId(p);
        Map<String,Object> challenge=one("""
            SELECT id,starts_at,ends_at,active FROM challenges
            WHERE id=:id AND active=true AND starts_at<=CURRENT_TIMESTAMP AND ends_at>CURRENT_TIMESTAMP
            """,Map.of("id",challengeId));
        String id=UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO challenge_participants(id,challenge_id,client_id)
            VALUES(:id,:challenge,:client)
            ON CONFLICT (challenge_id,client_id) DO NOTHING
            """,Map.of("id",id,"challenge",challengeId,"client",clientId));
        return one("SELECT * FROM challenge_participants WHERE challenge_id=:challenge AND client_id=:client",
            Map.of("challenge",challengeId,"client",clientId));
    }

    @Transactional
    public Map<String,Object> updateChallengeProgress(UserPrincipal p,String participantId,double progress) {
        if(progress<0 || progress>100000) throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        String clientId=clientId(p);
        Map<String,Object> row=one("""
            SELECT cp.*, c.starts_at,c.ends_at,c.points
            FROM challenge_participants cp JOIN challenges c ON c.id=cp.challenge_id
            WHERE cp.id=:id AND cp.client_id=:client
            FOR UPDATE
            """,Map.of("id",participantId,"client",clientId));
        jdbc.update("""
            UPDATE challenge_participants
            SET progress=:progress, completed=(:progress>=100)
            WHERE id=:id AND client_id=:client
            """,Map.of("progress",progress,"id",participantId,"client",clientId));
        if(progress>=100 && !Boolean.TRUE.equals(row.get("completed"))) award(p, "CHALLENGE_COMPLETED", participantId, ((Number)row.get("points")).intValue());
        return one("SELECT * FROM challenge_participants WHERE id=:id",Map.of("id",participantId));
    }

    @Transactional
    public Map<String,Object> gamification(UserPrincipal p) {
        String clientId=clientId(p);
        jdbc.update("""
            INSERT INTO gamification_accounts(id,client_id) VALUES(:id,:client)
            ON CONFLICT(client_id) DO NOTHING
            """,Map.of("id",UUID.randomUUID().toString(),"client",clientId));
        return one("SELECT * FROM gamification_accounts WHERE client_id=:client",Map.of("client",clientId));
    }

    private void award(UserPrincipal p,String type,String sourceKey,int points) {
        String clientId=clientId(p);
        jdbc.update("""
            INSERT INTO gamification_accounts(id,client_id) VALUES(:id,:client)
            ON CONFLICT(client_id) DO NOTHING
            """,Map.of("id",UUID.randomUUID().toString(),"client",clientId));
        Map<String,Object> account=one("SELECT id FROM gamification_accounts WHERE client_id=:client FOR UPDATE",Map.of("client",clientId));
        int inserted=jdbc.update("""
            INSERT INTO gamification_events(id,account_id,event_type,source_key,points)
            VALUES(:id,:account,:type,:source,:points)
            ON CONFLICT (account_id,event_type,source_key) DO NOTHING
            """,Map.of("id",UUID.randomUUID().toString(),"account",account.get("id"),"type",type,"source",sourceKey,"points",points));
        if(inserted==1) jdbc.update("""
            UPDATE gamification_accounts
            SET points=points+:points,
                level=GREATEST(1, ((points+:points)/100 + 1)::int)
            WHERE id=:id
            """,Map.of("points",points,"id",account.get("id")));
    }

    private void ensurePostVisible(UserPrincipal p,String postId) {
        int count=jdbc.queryForObject("""
            SELECT COUNT(*) FROM community_posts
            WHERE id=:id AND (visibility='COMMUNITY' OR author_user_id=:uid)
            """,Map.of("id",postId,"uid",p.id()),Integer.class);
        if(count==0) throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND);
    }

    private String clientId(UserPrincipal p) {
        try {
            return jdbc.queryForObject("SELECT id FROM client_profiles WHERE user_id=:uid AND active=true",Map.of("uid",p.id()),String.class);
        } catch(Exception e) { throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND); }
    }

    private Map<String,Object> one(String sql,Map<String,Object> params) {
        try { return jdbc.queryForMap(sql,params); }
        catch(Exception e) { throw new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND); }
    }
}
