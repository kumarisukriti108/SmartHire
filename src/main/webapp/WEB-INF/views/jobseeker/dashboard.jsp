<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Job Seeker Dashboard - SmartHire</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <style>
        /* Canonical Compact Dashboard Layout & Responsive Rhythm */
        html, body {
            margin: 0;
            padding: 0;
            background-color: #f8fafc;
            min-height: 100vh;
        }
        .app-container {
            display: flex;
            min-height: 100vh;
        }
        .app-main {
            flex: 1;
            display: flex;
            flex-direction: column;
            min-height: 100vh;
            background: #f8fafc;
            margin-left: 240px;
        }
        .landing-main-wrap {
            flex: 1;
            max-width: 1360px;
            width: 100%;
            margin: 0 auto;
            padding: 1.25rem 1.5rem;
            display: flex;
            flex-direction: column;
            gap: 1.25rem;
            box-sizing: border-box;
        }
        .sh-hero-compact {
            display: grid;
            grid-template-columns: 1.25fr 0.75fr;
            gap: 1.25rem;
            align-items: center;
            background: linear-gradient(135deg, #ffffff 0%, #eff6ff 100%);
            border-radius: 16px;
            padding: 1.1rem 1.35rem;
            border: 1px solid #e2e8f0;
            box-shadow: 0 4px 15px rgba(37, 99, 235, 0.03);
        }
        .sh-hero-title-sm {
            font-size: 1.85rem;
            font-weight: 900;
            line-height: 1.15;
            color: #0f172a;
            margin: 0 0 0.35rem 0;
            letter-spacing: -0.02em;
        }
        .sh-hero-title-sm .highlight {
            background: linear-gradient(135deg, #2563eb, #4f46e5);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
        }
        .sh-hero-sub-sm {
            font-size: 0.85rem;
            color: #475569;
            line-height: 1.4;
            margin: 0 0 0.75rem 0;
            max-width: 540px;
        }
        .sh-hero-btns {
            display: flex;
            align-items: center;
            gap: 0.75rem;
        }
        .btn-sh-primary {
            background: linear-gradient(135deg, #2563eb, #4f46e5);
            color: #ffffff;
            padding: 0.5rem 1.2rem;
            border-radius: 50px;
            font-weight: 700;
            font-size: 0.82rem;
            text-decoration: none;
            box-shadow: 0 3px 10px rgba(37, 99, 235, 0.2);
            transition: all 0.2s;
            display: inline-block;
        }
        .btn-sh-primary:hover {
            transform: translateY(-1px);
            box-shadow: 0 5px 14px rgba(37, 99, 235, 0.3);
            color: #ffffff;
        }
        .btn-sh-secondary {
            background: #ffffff;
            color: #1e293b;
            padding: 0.5rem 1.2rem;
            border-radius: 50px;
            font-weight: 700;
            font-size: 0.82rem;
            border: 1px solid #cbd5e1;
            text-decoration: none;
            transition: all 0.2s;
            display: inline-block;
        }
        .btn-sh-secondary:hover {
            background: #f8fafc;
            border-color: #94a3b8;
            color: #0f172a;
        }
        .sh-demo-card {
            background: #ffffff;
            border-radius: 14px;
            padding: 1rem;
            border: 1px solid #e2e8f0;
            box-shadow: 0 6px 16px rgba(0, 0, 0, 0.03);
            position: relative;
        }
        .sh-demo-badge {
            position: absolute;
            top: -10px;
            right: 14px;
            background: #f1f5f9;
            color: #64748b;
            font-size: 0.65rem;
            font-weight: 800;
            letter-spacing: 0.04em;
            padding: 0.15rem 0.55rem;
            border-radius: 50px;
            border: 1px solid #cbd5e1;
            text-transform: uppercase;
        }
        .sh-stats-strip {
            display: grid;
            grid-template-columns: repeat(4, 1fr);
            gap: 1rem;
        }
        .sh-stat-mini-card {
            background: #ffffff;
            border-radius: 14px;
            padding: 0.75rem 1rem;
            border: 1px solid #e2e8f0;
            display: flex;
            align-items: center;
            gap: 0.75rem;
            box-shadow: 0 2px 8px rgba(0,0,0,0.02);
        }
        .sh-stat-icon {
            width: 38px;
            height: 38px;
            border-radius: 10px;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 1.1rem;
            flex-shrink: 0;
        }
        .sh-action-panels {
            display: grid;
            grid-template-columns: 1fr 1fr 1.15fr;
            gap: 1.25rem;
            align-items: stretch;
        }
        .sh-panel-card {
            background: #ffffff;
            border-radius: 16px;
            padding: 1rem 1.15rem;
            border: 1px solid #e2e8f0;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            box-shadow: 0 4px 12px rgba(0,0,0,0.02);
        }
        .sh-search-mini-form {
            display: flex;
            flex-direction: column;
            gap: 0.45rem;
        }
        .sh-form-input-compact {
            padding: 0.45rem 0.65rem;
            border-radius: 8px;
            border: 1px solid #cbd5e1;
            font-size: 0.8rem;
            width: 100%;
            box-sizing: border-box;
        }
        @media (max-width: 1024px) {
            .sh-hero-compact { grid-template-columns: 1fr; }
            .sh-stats-strip { grid-template-columns: repeat(2, 1fr); }
            .sh-action-panels { grid-template-columns: 1fr; }
        }
        @media (max-width: 640px) {
            .app-main { margin-left: 0 !important; }
            .sh-stats-strip { grid-template-columns: 1fr; }
        }

        /* Explainable Smart Job Matches Modern Design */
        .smart-matches-container {
            background: #ffffff;
            border-radius: 16px;
            padding: 1.5rem;
            border: 1px solid #e2e8f0;
            box-shadow: 0 4px 15px rgba(0, 0, 0, 0.02);
            display: flex;
            flex-direction: column;
            gap: 1.25rem;
        }
        .smart-matches-header {
            display: flex;
            justify-content: space-between;
            align-items: flex-start;
            gap: 1rem;
            padding-bottom: 1rem;
            border-bottom: 1px solid #f1f5f9;
        }
        .smart-matches-pill {
            display: inline-flex;
            align-items: center;
            gap: 0.35rem;
            background: #eff6ff;
            color: #1d4ed8;
            font-size: 0.72rem;
            font-weight: 800;
            padding: 0.2rem 0.65rem;
            border-radius: 50px;
            border: 1px solid #dbeafe;
            margin-bottom: 0.35rem;
            letter-spacing: 0.02em;
        }
        .smart-matches-title {
            font-size: 1.3rem;
            font-weight: 900;
            color: #0f172a;
            margin: 0;
            letter-spacing: -0.01em;
        }
        .smart-matches-subtitle {
            font-size: 0.82rem;
            color: #64748b;
            margin: 0.3rem 0 0 0;
            line-height: 1.4;
        }
        .smart-matches-header-actions {
            display: flex;
            align-items: center;
            gap: 0.65rem;
            flex-shrink: 0;
        }
        .smart-matches-grid {
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
            gap: 1.35rem;
            align-items: stretch;
        }
        .smart-match-card {
            background: #ffffff;
            border: 1px solid #e2e8f0;
            border-radius: 16px;
            padding: 1.35rem;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            box-shadow: 0 2px 8px rgba(0, 0, 0, 0.03);
            transition: all 0.25s cubic-bezier(0.16, 1, 0.3, 1);
            position: relative;
        }
        .smart-match-card:hover {
            transform: translateY(-3px);
            box-shadow: 0 12px 24px -4px rgba(37, 99, 235, 0.12), 0 4px 8px -2px rgba(0, 0, 0, 0.04);
            border-color: #93c5fd;
        }
        .smart-match-card-body {
            flex: 1 1 auto;
            display: flex;
            flex-direction: column;
            gap: 0.9rem;
        }
        .smart-match-topbar {
            display: flex;
            justify-content: space-between;
            align-items: flex-start;
            gap: 0.75rem;
        }
        .smart-match-identity {
            flex: 1;
            min-width: 0;
        }
        .smart-job-title {
            font-size: 1.08rem;
            font-weight: 800;
            color: #0f172a;
            margin: 0 0 0.3rem 0;
            line-height: 1.3;
        }
        .smart-job-title a {
            color: inherit;
            text-decoration: none;
            transition: color 0.15s;
        }
        .smart-job-title a:hover {
            color: #2563eb;
        }
        .smart-job-company {
            font-size: 0.85rem;
            font-weight: 700;
            color: #2563eb;
            display: flex;
            align-items: center;
            gap: 0.35rem;
            margin-bottom: 0.35rem;
        }
        .smart-job-meta-row {
            display: flex;
            align-items: center;
            flex-wrap: wrap;
            gap: 0.45rem;
            font-size: 0.76rem;
            color: #64748b;
        }
        .smart-job-location {
            display: inline-flex;
            align-items: center;
            gap: 0.25rem;
            color: #475569;
            font-weight: 600;
        }
        .smart-job-type-pill {
            display: inline-flex;
            align-items: center;
            padding: 0.15rem 0.5rem;
            background: #f1f5f9;
            color: #334155;
            border-radius: 6px;
            font-size: 0.72rem;
            font-weight: 700;
            text-transform: capitalize;
        }
        .match-badge {
            display: inline-flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            padding: 0.35rem 0.65rem;
            border-radius: 10px;
            min-width: 62px;
            text-align: center;
            flex-shrink: 0;
            box-shadow: 0 1px 3px rgba(0,0,0,0.05);
        }
        .match-badge .badge-val {
            font-size: 1.1rem;
            font-weight: 900;
            line-height: 1;
            letter-spacing: -0.02em;
        }
        .match-badge .badge-tag {
            font-size: 0.62rem;
            font-weight: 800;
            text-transform: uppercase;
            letter-spacing: 0.05em;
            margin-top: 0.15rem;
        }
        .match-badge.badge-high {
            background: #ecfdf5;
            color: #065f46;
            border: 1px solid #a7f3d0;
        }
        .match-badge.badge-medium {
            background: #eff6ff;
            color: #1e40af;
            border: 1px solid #bfdbfe;
        }
        .match-badge.badge-low {
            background: #fff7ed;
            color: #c2410c;
            border: 1px solid #fed7aa;
        }
        .match-badge.badge-neutral {
            background: #f8fafc;
            color: #64748b;
            border: 1px solid #e2e8f0;
        }
        .match-progress-block {
            display: flex;
            flex-direction: column;
            gap: 0.35rem;
        }
        .match-progress-meta {
            display: flex;
            justify-content: space-between;
            align-items: center;
            font-size: 0.74rem;
            font-weight: 700;
        }
        .progress-label {
            color: #64748b;
            text-transform: uppercase;
            font-size: 0.68rem;
            letter-spacing: 0.04em;
        }
        .progress-pct {
            font-weight: 800;
        }
        .text-high { color: #059669; }
        .text-medium { color: #2563eb; }
        .text-low { color: #d97706; }
        .match-progress-track {
            background: #f1f5f9;
            border-radius: 50px;
            height: 7px;
            overflow: hidden;
            position: relative;
        }
        .match-progress-fill {
            height: 100%;
            border-radius: 50px;
            transition: width 0.5s ease-in-out;
        }
        .fill-high { background: linear-gradient(90deg, #10b981, #059669); }
        .fill-medium { background: linear-gradient(90deg, #3b82f6, #2563eb); }
        .fill-low { background: linear-gradient(90deg, #f59e0b, #d97706); }
        .match-formula-box {
            background: #f8fafc;
            border: 1px solid #e2e8f0;
            border-radius: 10px;
            padding: 0.65rem 0.85rem;
            display: flex;
            flex-direction: column;
            gap: 0.3rem;
            font-size: 0.76rem;
        }
        .formula-rule {
            color: #475569;
            font-weight: 600;
            display: flex;
            align-items: center;
            gap: 0.35rem;
            flex-wrap: wrap;
        }
        .formula-rule-badge {
            font-size: 0.65rem;
            font-weight: 800;
            text-transform: uppercase;
            background: #e2e8f0;
            color: #334155;
            padding: 0.1rem 0.4rem;
            border-radius: 4px;
        }
        .formula-calc {
            color: #0f172a;
            font-size: 0.78rem;
            font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
            background: #ffffff;
            border: 1px solid #f1f5f9;
            padding: 0.3rem 0.55rem;
            border-radius: 6px;
        }
        .formula-calc strong {
            color: #2563eb;
            font-weight: 800;
        }
        .formula-note {
            color: #64748b;
            font-size: 0.75rem;
            font-style: italic;
        }
        .skills-section {
            display: flex;
            flex-direction: column;
            gap: 0.65rem;
        }
        .skills-group {
            display: flex;
            flex-direction: column;
            gap: 0.3rem;
        }
        .skills-group-title {
            font-size: 0.72rem;
            font-weight: 800;
            text-transform: uppercase;
            letter-spacing: 0.04em;
            display: flex;
            align-items: center;
            gap: 0.3rem;
        }
        .title-matched { color: #166534; }
        .title-missing { color: #991b1b; }
        .skills-badge-list {
            display: flex;
            flex-wrap: wrap;
            gap: 0.35rem;
        }
        .skill-badge-item {
            display: inline-flex;
            align-items: center;
            gap: 0.25rem;
            font-size: 0.73rem;
            font-weight: 700;
            padding: 0.22rem 0.55rem;
            border-radius: 6px;
            line-height: 1.2;
        }
        .badge-matched-item {
            background: #ecfdf5;
            color: #065f46;
            border: 1px solid #a7f3d0;
        }
        .badge-missing-item {
            background: #fef2f2;
            color: #991b1b;
            border: 1px solid #fecaca;
        }
        .skill-empty-note {
            font-size: 0.74rem;
            color: #94a3b8;
            font-style: italic;
        }
        .skill-perfect-note {
            font-size: 0.74rem;
            font-weight: 700;
            color: #16a34a;
            display: inline-flex;
            align-items: center;
            gap: 0.25rem;
        }
        .smart-match-footer {
            margin-top: 1.25rem;
            padding-top: 1rem;
            border-top: 1px solid #f1f5f9;
            display: flex;
            align-items: center;
            gap: 0.65rem;
        }
        .btn-match-action {
            flex: 1;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            padding: 0.55rem 0.85rem;
            border-radius: 8px;
            font-size: 0.82rem;
            font-weight: 700;
            text-decoration: none;
            text-align: center;
            height: 38px;
            box-sizing: border-box;
            transition: all 0.2s ease;
            white-space: nowrap;
        }
        .btn-match-outline {
            background: #ffffff;
            color: #334155;
            border: 1px solid #cbd5e1;
        }
        .btn-match-outline:hover {
            background: #f8fafc;
            border-color: #94a3b8;
            color: #0f172a;
        }
        .btn-match-primary {
            background: #2563eb;
            color: #ffffff;
            border: 1px solid #2563eb;
        }
        .btn-match-primary:hover {
            background: #1d4ed8;
            border-color: #1d4ed8;
            box-shadow: 0 4px 12px rgba(37, 99, 235, 0.25);
        }
        .btn-match-applied {
            background: #f0fdf4;
            color: #166534;
            border: 1px solid #bbf7d0;
            cursor: default;
        }
        .smart-matches-empty {
            background: #ffffff;
            border: 1px dashed #cbd5e1;
            border-radius: 16px;
            padding: 2.25rem 1.5rem;
            text-align: center;
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
        }
        .smart-matches-empty.empty-warning {
            background: #fffbeb;
            border-color: #fde68a;
        }
        .empty-icon-circle {
            width: 52px;
            height: 52px;
            border-radius: 50%;
            background: #eff6ff;
            color: #2563eb;
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 1.6rem;
            margin-bottom: 0.85rem;
        }
        .empty-warning .empty-icon-circle {
            background: #fef3c7;
            color: #d97706;
        }
        .empty-state-title {
            font-size: 1.1rem;
            font-weight: 800;
            color: #0f172a;
            margin: 0 0 0.35rem 0;
        }
        .empty-warning .empty-state-title {
            color: #92400e;
        }
        .empty-state-text {
            font-size: 0.84rem;
            color: #64748b;
            max-width: 480px;
            margin: 0 0 1.25rem 0;
            line-height: 1.5;
        }
        .empty-warning .empty-state-text {
            color: #b45309;
        }
        .empty-state-actions {
            display: flex;
            align-items: center;
            gap: 0.65rem;
        }
        @media (max-width: 768px) {
            .smart-matches-grid {
                grid-template-columns: 1fr;
            }
            .smart-matches-header {
                flex-direction: column;
                align-items: flex-start;
            }
            .smart-matches-header-actions {
                width: 100%;
                justify-content: flex-start;
            }
            .smart-match-footer {
                flex-direction: column;
            }
            .btn-match-action {
                width: 100%;
            }
        }
    </style>
</head>
<body>
    <div class="app-container">
        <!-- Sidebar Navigation -->
        <jsp:include page="/WEB-INF/views/common/sidebar.jsp">
            <jsp:param name="activePage" value="dashboard"/>
        </jsp:include>

        <!-- Main Content Area -->
        <div class="app-main">
            <!-- Header Navbar -->
            <jsp:include page="/WEB-INF/views/common/header.jsp" />

            <!-- Canonical Dashboard Main Wrap -->
            <main class="landing-main-wrap">
                
                <!-- 1. HERO COMPACT SECTION -->
                <section class="sh-hero-compact">
                    <div>
                        <div style="display: inline-flex; align-items: center; gap: 0.35rem; background: #dbeafe; color: #1e40af; font-size: 0.7rem; font-weight: 700; padding: 0.2rem 0.65rem; border-radius: 50px; margin-bottom: 0.4rem;">
                            🎓 Candidate Workspace
                        </div>
                        <h1 class="sh-hero-title-sm">
                            Welcome back, <span class="highlight">${not empty sessionScope.user.name ? sessionScope.user.name : sessionScope.userName}!</span> 👋
                        </h1>
                        <p class="sh-hero-sub-sm">
                            Track your active applications, match your resume against live job vacancies, and schedule upcoming interviews in real-time.
                        </p>
                        <div class="sh-hero-btns">
                            <a href="${pageContext.request.contextPath}/jobs" class="btn-sh-primary">
                                💼 Browse Vacancies →
                            </a>
                            <a href="${pageContext.request.contextPath}/resume-match" class="btn-sh-secondary">
                                ✨ Smart Resume Match
                            </a>
                        </div>
                    </div>

                    <!-- Right Column: Candidate Profile Card -->
                    <div class="sh-demo-card">
                        <span class="sh-demo-badge">${profileCompletion}% COMPLETE</span>
                        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.3rem;">
                            <span style="background: #dcfce7; color: #15803d; font-size: 0.7rem; font-weight: 800; padding: 0.15rem 0.55rem; border-radius: 50px;">
                                🟢 Candidate Profile
                            </span>
                            <span style="font-size: 0.7rem; color: #64748b; font-weight: 600;">Active Account</span>
                        </div>
                        <h3 style="font-size: 1rem; font-weight: 800; color: #0f172a; margin: 0 0 0.15rem 0;">
                            ${not empty jobSeeker.name ? jobSeeker.name : sessionScope.userName}
                        </h3>
                        <p style="font-size: 0.8rem; color: #64748b; font-weight: 600; margin-bottom: 0.5rem;">
                            ${not empty jobSeeker.location ? jobSeeker.location : 'Location Not Set'} • ${not empty jobSeeker.education ? jobSeeker.education : 'Education Pending'}
                        </p>
                        <div style="background: #e2e8f0; border-radius: 50px; height: 6px; overflow: hidden; margin-bottom: 0.6rem;">
                            <div style="background: linear-gradient(90deg, #2563eb, #10b981); height: 100%; width: ${profileCompletion}%;"></div>
                        </div>
                        <a href="${pageContext.request.contextPath}/profile" style="display: block; text-align: center; background: #f1f5f9; color: #2563eb; font-weight: 700; font-size: 0.78rem; padding: 0.35rem; border-radius: 8px; text-decoration: none;">
                            Update Candidate Profile →
                        </a>
                    </div>
                </section>

                <!-- 2. QUICK STATS STRIP (4 Mini Cards) -->
                <section class="sh-stats-strip">
                    <div class="sh-stat-mini-card">
                        <div class="sh-stat-icon" style="background: #eff6ff; color: #2563eb;">💼</div>
                        <div>
                            <div style="font-size: 0.95rem; font-weight: 900; color: #0f172a;">${activeJobsCount}</div>
                            <div style="font-size: 0.72rem; color: #64748b; font-weight: 600;">Active Jobs Available</div>
                        </div>
                    </div>
                    <div class="sh-stat-mini-card">
                        <div class="sh-stat-icon" style="background: #f0fdf4; color: #16a34a;">📄</div>
                        <div>
                            <div style="font-size: 0.95rem; font-weight: 900; color: #0f172a;">${applicationsCount}</div>
                            <div style="font-size: 0.72rem; color: #64748b; font-weight: 600;">Applications Submitted</div>
                        </div>
                    </div>
                    <div class="sh-stat-mini-card">
                        <div class="sh-stat-icon" style="background: #faf5ff; color: #9333ea;">📅</div>
                        <div>
                            <div style="font-size: 0.95rem; font-weight: 900; color: #0f172a;">${interviewsCount}</div>
                            <div style="font-size: 0.72rem; color: #64748b; font-weight: 600;">Interviews Scheduled</div>
                        </div>
                    </div>
                    <div class="sh-stat-mini-card">
                        <div class="sh-stat-icon" style="background: #fff7ed; color: #ea580c;">🔔</div>
                        <div>
                            <div style="font-size: 0.95rem; font-weight: 900; color: #0f172a;">${unreadNotificationsCount}</div>
                            <div style="font-size: 0.72rem; color: #64748b; font-weight: 600;">Unread Alerts</div>
                        </div>
                    </div>
                </section>

                <!-- 2.5 SMART JOB MATCHES SECTION (Requirement 1 & 5) -->
                <section class="smart-matches-container">
                    <!-- Section Header -->
                    <div class="smart-matches-header">
                        <div>
                            <div class="smart-matches-pill">
                                <span>✨</span> Explainable Job Matching
                            </div>
                            <h2 class="smart-matches-title">
                                Smart Job Matches
                            </h2>
                            <p class="smart-matches-subtitle">
                                Recommended vacancies ranked by verified profile skill compatibility.
                            </p>
                        </div>
                        <div class="smart-matches-header-actions">
                            <a href="${pageContext.request.contextPath}/profile" class="btn btn-sm btn-outline" style="font-size: 0.78rem;">
                                ⚙️ Manage Skills (${not empty candidateSkills ? candidateSkills.size() : 0})
                            </a>
                            <a href="${pageContext.request.contextPath}/jobs" class="btn btn-sm btn-primary" style="font-size: 0.78rem;">
                                View All Jobs →
                            </a>
                        </div>
                    </div>

                    <c:choose>
                        <%-- Case A: Candidate has no skills in profile --%>
                        <c:when test="${not hasCandidateSkills}">
                            <div class="smart-matches-empty empty-warning">
                                <div class="empty-icon-circle">💡</div>
                                <h3 class="empty-state-title">
                                    No Skills Added to Your Profile Yet
                                </h3>
                                <p class="empty-state-text">
                                    Our explainable smart matching system requires your skills to calculate compatibility scores and generate tailored recommendations.
                                </p>
                                <div class="empty-state-actions">
                                    <a href="${pageContext.request.contextPath}/profile" class="btn btn-primary" style="font-size: 0.85rem;">
                                        ➕ Add Skills to Your Profile Now →
                                    </a>
                                </div>
                            </div>
                        </c:when>

                        <%-- Case B: Candidate has skills, display matches --%>
                        <c:when test="${not empty smartJobMatches}">
                            <c:if test="${not empty skillGapRecommendations}">
                                <div style="background: #fffbeb; border: 1px solid #fde68a; border-radius: 12px; padding: 0.9rem 1.1rem; display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 0.75rem;">
                                    <div style="flex: 1; min-width: 240px;">
                                        <div style="font-size: 0.78rem; font-weight: 800; color: #92400e; margin-bottom: 0.35rem;">
                                            💡 Skill-Gap Recommendations (Based on Active Jobs)
                                        </div>
                                        <div style="display: flex; flex-wrap: wrap; gap: 0.4rem;">
                                            <c:forEach var="gap" items="${skillGapRecommendations}" begin="0" end="4">
                                                <span style="display: inline-flex; align-items: center; gap: 0.3rem; background: #ffffff; border: 1px solid #fcd34d; color: #78350f; padding: 0.2rem 0.55rem; border-radius: 8px; font-size: 0.75rem; font-weight: 700;" title="Required by: ${gap.targetJobsSummary}">
                                                    + ${gap.skillName} <span style="color: #b45309; font-weight: 600;">(${gap.demandJobCount} job<c:if test="${gap.demandJobCount > 1}">s</c:if>, up to +${gap.maxPotentialBoostPct}%)</span>
                                                </span>
                                            </c:forEach>
                                        </div>
                                    </div>
                                    <a href="${pageContext.request.contextPath}/profile" class="btn btn-sm btn-outline" style="font-size: 0.75rem; border-color: #d97706; color: #92400e; white-space: nowrap;">
                                        Close Skill Gaps →
                                    </a>
                                </div>
                            </c:if>

                            <div class="smart-matches-grid">
                                <c:forEach var="match" items="${smartJobMatches}">
                                    <div class="smart-match-card">
                                        <div class="smart-match-card-body">
                                            <!-- Top Bar: 1. Job Title, 2. Company Name, 3. Location, 4. Job Type + Match Badge -->
                                            <div class="smart-match-topbar">
                                                <div class="smart-match-identity">
                                                    <!-- 1. Job Title -->
                                                    <h3 class="smart-job-title">
                                                        <a href="${pageContext.request.contextPath}/job-detail?id=${match.job.id}">
                                                            ${match.jobTitle}
                                                        </a>
                                                    </h3>
                                                    <!-- 2. Company Name -->
                                                    <div class="smart-job-company">
                                                        <span>🏢</span> ${match.companyName}
                                                    </div>
                                                    <!-- 3. Location & 4. Employment Type -->
                                                    <div class="smart-job-meta-row">
                                                        <span class="smart-job-location">
                                                            <span>📍</span> ${not empty match.job.location ? match.job.location : 'Remote'}
                                                        </span>
                                                        <span style="color: #cbd5e1;">&bull;</span>
                                                        <span class="smart-job-type-pill">
                                                            ${match.job.jobType}
                                                        </span>
                                                    </div>
                                                </div>

                                                <!-- Prominent Percentage Badge (Requirement 3) -->
                                                <c:choose>
                                                    <c:when test="${match.percentageApplicable}">
                                                        <div class="match-badge ${match.matchPercentage >= 75 ? 'badge-high' : (match.matchPercentage >= 50 ? 'badge-medium' : 'badge-low')}">
                                                            <span class="badge-val">${match.matchPercentage}%</span>
                                                            <span class="badge-tag">Match</span>
                                                        </div>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <div class="match-badge badge-neutral" title="${match.matchMessage}">
                                                            <span class="badge-val">N/A</span>
                                                            <span class="badge-tag">Fit</span>
                                                        </div>
                                                    </c:otherwise>
                                                </c:choose>
                                            </div>

                                            <!-- Visual Progress Bar (Requirement 3) -->
                                            <c:if test="${match.percentageApplicable}">
                                                <div class="match-progress-block">
                                                    <div class="match-progress-meta">
                                                        <span class="progress-label">Skill Compatibility</span>
                                                        <span class="progress-pct ${match.matchPercentage >= 75 ? 'text-high' : (match.matchPercentage >= 50 ? 'text-medium' : 'text-low')}">${match.matchPercentage}%</span>
                                                    </div>
                                                    <div class="match-progress-track">
                                                        <div class="match-progress-fill ${match.matchPercentage >= 75 ? 'fill-high' : (match.matchPercentage >= 50 ? 'fill-medium' : 'fill-low')}" style="width: ${match.matchPercentage}%;"></div>
                                                    </div>
                                                </div>
                                            </c:if>

                                            <!-- Matching Formula Callout Box (Requirement 4) -->
                                            <div class="match-formula-box">
                                                <div class="formula-rule">
                                                    <span class="formula-rule-badge">Formula</span>
                                                    <span><strong>Match Score</strong> = (Matched Required Skills / Total Required Skills) &times; 100</span>
                                                </div>
                                                <c:choose>
                                                    <c:when test="${match.percentageApplicable}">
                                                        <div class="formula-calc">
                                                            Calculation: (${match.matchedSkillsCount} / ${match.totalRequiredSkillsCount}) &times; 100 = <strong>${match.matchPercentage}%</strong>
                                                        </div>
                                                    </c:when>
                                                    <c:otherwise>
                                                        <div class="formula-note">
                                                            ℹ️ ${match.matchMessage}
                                                        </div>
                                                    </c:otherwise>
                                                </c:choose>
                                            </div>

                                            <!-- Skills Breakdown: Matched (Green) and Missing (Red) Badges (Requirement 5) -->
                                            <div class="skills-section">
                                                <!-- Matched Skills (Green) -->
                                                <div class="skills-group">
                                                    <div class="skills-group-title title-matched">
                                                        <span>✓</span> Matched Skills (${match.matchedSkills.size()}):
                                                    </div>
                                                    <div class="skills-badge-list">
                                                        <c:choose>
                                                            <c:when test="${not empty match.matchedSkills}">
                                                                <c:forEach var="s" items="${match.matchedSkills}">
                                                                    <span class="skill-badge-item badge-matched-item">✓ ${s}</span>
                                                                </c:forEach>
                                                            </c:when>
                                                            <c:otherwise>
                                                                <span class="skill-empty-note">No required skills currently matched</span>
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </div>
                                                </div>

                                                <!-- Missing Skills (Red/Crimson) -->
                                                <div class="skills-group">
                                                    <div class="skills-group-title title-missing">
                                                        <span>✕</span> Missing Required Skills (${match.missingSkills.size()}):
                                                    </div>
                                                    <div class="skills-badge-list">
                                                        <c:choose>
                                                            <c:when test="${not empty match.missingSkills}">
                                                                <c:forEach var="s" items="${match.missingSkills}">
                                                                    <span class="skill-badge-item badge-missing-item">✕ ${s}</span>
                                                                </c:forEach>
                                                            </c:when>
                                                            <c:otherwise>
                                                                <span class="skill-perfect-note">✓ You meet 100% of required skills!</span>
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </div>
                                                </div>

                                                <c:if test="${not empty match.skillGapRecommendation}">
                                                    <div style="margin-top: 0.55rem; font-size: 0.74rem; color: #92400e; background: #fffbeb; border-left: 3px solid #f59e0b; padding: 0.35rem 0.55rem; border-radius: 4px;">
                                                        <strong>💡 Skill-Gap Tip:</strong> ${match.skillGapRecommendation}
                                                    </div>
                                                </c:if>
                                            </div>
                                        </div>

                                        <!-- Aligned Card Footer Action Buttons (Requirement 6) -->
                                        <div class="smart-match-footer">
                                            <a href="${pageContext.request.contextPath}/job-detail?id=${match.job.id}" class="btn-match-action btn-match-outline">
                                                View Job
                                            </a>
                                            <c:choose>
                                                <c:when test="${match.alreadyApplied}">
                                                    <span class="btn-match-action btn-match-applied">
                                                        ✓ Applied
                                                    </span>
                                                </c:when>
                                                <c:otherwise>
                                                    <a href="${pageContext.request.contextPath}/job-detail?id=${match.job.id}#apply" class="btn-match-action btn-match-primary">
                                                        Apply Now →
                                                    </a>
                                                </c:otherwise>
                                            </c:choose>
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:when>

                        <%-- Case C: No jobs match (Requirement 10) --%>
                        <c:otherwise>
                            <div class="smart-matches-empty">
                                <div class="empty-icon-circle">🔍</div>
                                <h3 class="empty-state-title">No Matching Jobs Found Right Now</h3>
                                <p class="empty-state-text">
                                    None of the active job openings currently match your registered skill profile. Expand your skill list or explore all current job listings.
                                </p>
                                <div class="empty-state-actions">
                                    <a href="${pageContext.request.contextPath}/profile" class="btn btn-sm btn-outline">
                                        ⚙️ Update Profile Skills
                                    </a>
                                    <a href="${pageContext.request.contextPath}/jobs" class="btn btn-sm btn-primary">
                                        💼 Browse All Vacancies →
                                    </a>
                                </div>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </section>

                <!-- 3. ACTION PANELS (3 Columns) -->
                <section class="sh-action-panels">
                    <!-- Panel 1: Recent Applications -->
                    <div class="sh-panel-card">
                        <div>
                            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.4rem;">
                                <h3 style="font-size: 0.9rem; font-weight: 800; color: #1e3a8a; margin: 0;">
                                    My Applications
                                </h3>
                                <a href="${pageContext.request.contextPath}/applications" style="font-size: 0.72rem; font-weight: 700; color: #2563eb;">View All →</a>
                            </div>
                            <c:choose>
                                <c:when test="${not empty recentApplications}">
                                    <ul style="padding-left: 0; list-style: none; margin: 0 0 0.6rem 0; font-size: 0.78rem; color: #475569;">
                                        <c:forEach var="app" items="${recentApplications}">
                                            <li style="display: flex; justify-content: space-between; align-items: center; padding: 0.3rem 0; border-bottom: 1px solid #f1f5f9;">
                                                <span>Application #${app.id}</span>
                                                <span class="badge badge-info" style="font-size: 0.68rem; padding: 0.12rem 0.45rem;">${app.status}</span>
                                            </li>
                                        </c:forEach>
                                    </ul>
                                </c:when>
                                <c:otherwise>
                                    <p style="font-size: 0.78rem; color: #64748b; margin: 0.4rem 0 0.75rem 0;">No active applications submitted yet.</p>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <a href="${pageContext.request.contextPath}/jobs" class="btn-sh-primary" style="text-align: center; font-size: 0.78rem; padding: 0.4rem;">
                            Explore Job Market →
                        </a>
                    </div>

                    <!-- Panel 2: Career Tools -->
                    <div class="sh-panel-card">
                        <div>
                            <h3 style="font-size: 0.9rem; font-weight: 800; color: #0f172a; margin: 0 0 0.35rem 0;">
                                Career Tools
                            </h3>
                            <ul style="padding-left: 1rem; margin: 0 0 0.6rem 0; font-size: 0.78rem; color: #475569; line-height: 1.45;">
                                <li style="margin-bottom: 0.2rem;"><a href="${pageContext.request.contextPath}/resume-match" style="color: #475569; font-weight: 600;">Resume Analyzer</a>: Skill match score</li>
                                <li style="margin-bottom: 0.2rem;"><a href="${pageContext.request.contextPath}/profile" style="color: #475569; font-weight: 600;">Profile Optimization</a>: Update details</li>
                                <li><a href="${pageContext.request.contextPath}/notifications" style="color: #475569; font-weight: 600;">Alert Notifications</a>: View alerts</li>
                            </ul>
                        </div>
                        <a href="${pageContext.request.contextPath}/resume-match" class="btn-sh-secondary" style="text-align: center; font-size: 0.78rem; padding: 0.4rem; border-color: #2563eb; color: #2563eb;">
                            Launch Resume Matcher →
                        </a>
                    </div>

                    <!-- Panel 3: Quick Job Search Form -->
                    <div class="sh-panel-card" style="background: #f8fafc; border-color: #cbd5e1;">
                        <div>
                            <h3 style="font-size: 0.9rem; font-weight: 800; color: #0f172a; margin: 0 0 0.35rem 0;">
                                Quick Job Search
                            </h3>
                            <form action="${pageContext.request.contextPath}/jobs" method="get" class="sh-search-mini-form">
                                <input type="text" name="keyword" class="sh-form-input-compact" placeholder="Title, skill, or keyword..." />
                                <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 0.35rem;">
                                    <select name="location" class="sh-form-input-compact">
                                        <option value="">Any Location</option>
                                        <option value="Bangalore">Bangalore</option>
                                        <option value="Mumbai">Mumbai</option>
                                        <option value="Delhi">Delhi</option>
                                        <option value="Remote">Remote</option>
                                    </select>
                                    <select name="jobType" class="sh-form-input-compact">
                                        <option value="">Any Type</option>
                                        <option value="FULL_TIME">Full Time</option>
                                        <option value="PART_TIME">Part Time</option>
                                        <option value="REMOTE">Remote</option>
                                    </select>
                                </div>
                                <button type="submit" class="btn-sh-primary" style="width: 100%; font-size: 0.78rem; padding: 0.4rem; border: none; margin-top: 0.1rem; cursor: pointer;">
                                    Search Jobs →
                                </button>
                            </form>
                        </div>
                    </div>
                </section>

            </main>
            
            <jsp:include page="/WEB-INF/views/common/footer.jsp" />
        </div>
    </div>
    <script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
