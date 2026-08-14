package com.studentos.admin;

import com.studentos.auth.*;
import com.studentos.common.ApiException;
import com.studentos.profile.*;
import com.studentos.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminUserService {
    private static final Set<String> SORTS = Set.of("id", "name", "email", "role", "status", "createdAt", "lastLoginAt");
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final RefreshTokenRepository refreshTokens;
    private final AuditLogService audit;
    private final AdminRateLimiter rateLimiter;
    private final JdbcTemplate jdbc;

    public AdminUserService(UserRepository users, ProfileRepository profiles, RefreshTokenRepository refreshTokens,
                            AuditLogService audit, AdminRateLimiter rateLimiter, JdbcTemplate jdbc) {
        this.users = users; this.profiles = profiles; this.refreshTokens = refreshTokens;
        this.audit = audit; this.rateLimiter = rateLimiter; this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Page<AdminDtos.UserView> list(String search, String role, String status, Integer graduationYear,
                                        String company, LocalDateTime createdFrom, LocalDateTime createdTo,
                                        int page, int size, String sort, String direction) {
        String sortField = SORTS.contains(sort) ? sort : "createdAt";
        Sort order = Sort.by(sortField);
        order = "asc".equalsIgnoreCase(direction) ? order.ascending() : order.descending();
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(size, 1), 100), order);
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String term = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("name")), term),
                        cb.like(cb.lower(root.get("email")), term), cb.like(root.get("phone"), term)));
            }
            if (role != null && !role.isBlank()) predicates.add(cb.equal(root.get("role"), parseRole(role)));
            if (status != null && !status.isBlank()) predicates.add(cb.equal(root.get("status"), parseStatus(status)));
            if (createdFrom != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), createdFrom));
            if (createdTo != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), createdTo));
            if (graduationYear != null || (company != null && !company.isBlank())) {
                var sub = query.subquery(Long.class);
                var profile = sub.from(StudentProfile.class);
                List<Predicate> profilePredicates = new ArrayList<>();
                profilePredicates.add(cb.equal(profile.get("user").get("id"), root.get("id")));
                if (graduationYear != null) profilePredicates.add(cb.equal(profile.get("graduationYear"), graduationYear));
                if (company != null && !company.isBlank()) profilePredicates.add(cb.like(cb.lower(profile.get("dreamCompany")), "%" + company.toLowerCase(Locale.ROOT) + "%"));
                sub.select(profile.get("user").get("id")).where(profilePredicates.toArray(Predicate[]::new));
                predicates.add(cb.exists(sub));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return users.findAll(spec, pageable).map(AdminUserService::view);
    }

    @Transactional(readOnly = true)
    public AdminDtos.UserDetail detail(Long id) {
        User user = requireUser(id);
        StudentProfile profile = profiles.findByUserId(id).orElse(null);
        int completion = 0;
        if (profile != null) {
            Object[] fields = {profile.getCollege(), profile.getBranch(), profile.getGraduationYear(), profile.getCareerGoal(), profile.getDreamCompany(), profile.getSkills()};
            completion = (int) Math.round(Arrays.stream(fields).filter(Objects::nonNull).count() * 100.0 / fields.length);
        }
        long posts = count("SELECT COUNT(*) FROM community_posts WHERE user_id=?", id);
        long reports = count("SELECT COUNT(*) FROM reports WHERE target_type='USER' AND target_id=?", id);
        long connections = count("SELECT COUNT(*) FROM connections WHERE (requester_id=? OR receiver_id=?) AND status='ACCEPTED'", id, id);
        long applications = count("SELECT (SELECT COUNT(*) FROM opportunity_applications WHERE user_id=?) + (SELECT COUNT(*) FROM placement_applications WHERE user_id=?)", id, id);
        String placementStatus = count("SELECT COUNT(*) FROM placement_applications WHERE user_id=? AND status IN ('SELECTED','OFFERED')", id) > 0 ? "PLACED" : "NOT_PLACED";
        return new AdminDtos.UserDetail(view(user), profile == null ? null : profile.getGraduationYear(),
                profile == null ? null : profile.getCareerGoal(), profile == null ? null : profile.getCareerGoal(),
                profile == null ? null : profile.getDreamCompany(), completion, posts, reports, connections, applications, placementStatus);
    }

    @Transactional
    public AdminDtos.UserView changeStatus(UserPrincipal actor, Long id, User.Status status, AdminDtos.StatusRequest request) {
        return changeStatus(actor, id, status, request, "USER_" + status.name());
    }

    @Transactional
    public AdminDtos.UserView changeStatus(UserPrincipal actor, Long id, User.Status status,
                                            AdminDtos.StatusRequest request, String auditAction) {
        rateLimiter.check(actor.id());
        User target = requireUser(id);
        if ("ADMIN".equals(actor.role()) && Set.of(User.Role.ADMIN, User.Role.SUPER_ADMIN).contains(target.getRole()) && !actor.id().equals(id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "An ADMIN cannot modify an equal or higher administrative account");
        }
        protectSelfAndFinalAdmin(actor, target, status);
        target.setStatus(status);
        target.setActive(status == User.Status.ACTIVE);
        target.setStatusReason(clean(request == null ? null : request.reason()));
        target.setStatusChangedBy(actor.id());
        target.setStatusChangedAt(LocalDateTime.now());
        target.setSuspendedUntil(status == User.Status.SUSPENDED && request != null && request.durationDays() != null
                ? LocalDateTime.now().plusDays(request.durationDays()) : null);
        users.save(target);
        if (status != User.Status.ACTIVE) revokeSessions(id);
        audit.record(actor, auditAction, "USER", id, "Changed account status to " + status.name());
        return view(target);
    }

    @Transactional(readOnly = true)
    public Map<String, String> roles(Long id) { return Map.of("role", requireUser(id).getRole().name()); }

    @Transactional
    public AdminDtos.UserView changeRole(UserPrincipal actor, Long id, String roleName) {
        rateLimiter.check(actor.id());
        if (!"SUPER_ADMIN".equals(actor.role())) throw new ApiException(HttpStatus.FORBIDDEN, "Only a SUPER_ADMIN can change roles");
        if (actor.id().equals(id)) throw new ApiException(HttpStatus.FORBIDDEN, "You cannot change your own role");
        User target = requireUser(id);
        User.Role next = parseRole(roleName);
        if (target.getRole() == User.Role.SUPER_ADMIN && next != User.Role.SUPER_ADMIN && users.countByRole(User.Role.SUPER_ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "At least one SUPER_ADMIN account must remain.");
        }
        User.Role previous = target.getRole();
        target.setRole(next);
        users.save(target);
        revokeSessions(id);
        audit.record(actor, "ROLE_CHANGED", "USER", id, "Changed role from " + previous + " to " + next);
        return view(target);
    }

    private void protectSelfAndFinalAdmin(UserPrincipal actor, User target, User.Status status) {
        if (actor.id().equals(target.getId()) && status != User.Status.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot disable your own administrative account");
        }
        if (target.getRole() == User.Role.SUPER_ADMIN && status != User.Status.ACTIVE && users.countByRole(User.Role.SUPER_ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "At least one SUPER_ADMIN account must remain.");
        }
    }

    private void revokeSessions(Long id) {
        LocalDateTime now = LocalDateTime.now();
        refreshTokens.findByUserIdAndRevokedAtIsNull(id).forEach(token -> token.setRevokedAt(now));
    }
    private User requireUser(Long id) { return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found")); }
    private long count(String sql, Object... args) { Long value = jdbc.queryForObject(sql, Long.class, args); return value == null ? 0 : value; }
    private static String clean(String value) { return value == null ? null : value.replace("<", "&lt;").replace(">", "&gt;").trim(); }
    private static User.Role parseRole(String value) { try { return User.Role.valueOf(value.trim().toUpperCase(Locale.ROOT)); } catch (Exception ex) { throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role"); } }
    private static User.Status parseStatus(String value) { try { return User.Status.valueOf(value.trim().toUpperCase(Locale.ROOT)); } catch (Exception ex) { throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid account status"); } }
    static AdminDtos.UserView view(User user) { return new AdminDtos.UserView(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getRole().name(), user.getStatus().name(), user.isEmailVerified(), user.isPhoneVerified(), user.getCreatedAt(), user.getLastLoginAt()); }
}
