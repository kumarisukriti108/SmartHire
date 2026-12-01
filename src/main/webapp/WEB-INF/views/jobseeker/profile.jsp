<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Profile - SmartHire</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <style>
        .skill-pill-editable {
            display: inline-flex;
            align-items: center;
            gap: 0.4rem;
            background: #f1f5f9;
            border: 1px solid #cbd5e1;
            color: #0f172a;
            font-size: 0.82rem;
            font-weight: 700;
            padding: 0.35rem 0.65rem;
            border-radius: 8px;
            margin: 0.25rem;
            transition: all 0.2s ease;
        }
        .skill-pill-editable:hover {
            border-color: #94a3b8;
            background: #e2e8f0;
        }
        .skill-remove-btn {
            background: none;
            border: none;
            color: #ef4444;
            font-size: 0.9rem;
            cursor: pointer;
            font-weight: 900;
            padding: 0;
            line-height: 1;
            display: inline-flex;
            align-items: center;
            justify-content: center;
            width: 16px;
            height: 16px;
            border-radius: 50%;
            transition: background 0.15s;
        }
        .skill-remove-btn:hover {
            background: #fee2e2;
        }
        .skills-action-bar {
            display: flex;
            flex-wrap: wrap;
            gap: 0.75rem;
            align-items: center;
            padding-top: 1rem;
            border-top: 1px solid var(--border-color);
            margin-top: 1rem;
        }
        .empty-skills-notice {
            background: #fff7ed;
            border: 1px dashed #fed7aa;
            color: #c2410c;
            padding: 0.75rem 1rem;
            border-radius: 8px;
            font-size: 0.82rem;
            font-weight: 600;
            margin-bottom: 0.75rem;
        }
    </style>
</head>
<body>
    <div class="app-container">
        <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />
        
        <div class="app-main">
            <jsp:include page="/WEB-INF/views/common/header.jsp" />
            
            <main class="content-body">
                <c:if test="${not empty sessionScope.profileSuccessMessage}">
                    <div class="alert alert-success alert-auto-dismiss">
                        <span>✓</span> ${sessionScope.profileSuccessMessage}
                    </div>
                    <% session.removeAttribute("profileSuccessMessage"); %>
                </c:if>

                <c:if test="${not empty sessionScope.profileInfoMessage}">
                    <div class="alert alert-info alert-auto-dismiss">
                        <span>ℹ️</span> ${sessionScope.profileInfoMessage}
                    </div>
                    <% session.removeAttribute("profileInfoMessage"); %>
                </c:if>

                <c:if test="${not empty sessionScope.profileErrorMessage}">
                    <div class="alert alert-danger alert-auto-dismiss">
                        <span>⚠️</span> ${sessionScope.profileErrorMessage}
                    </div>
                    <% session.removeAttribute("profileErrorMessage"); %>
                </c:if>

                <div class="grid-cols-3">
                    <!-- Left Summary Column -->
                    <div style="display: flex; flex-direction: column; gap: 1.5rem;">
                        <!-- Summary Card -->
                        <div class="card">
                            <div style="text-align: center; padding-bottom: 1rem; border-bottom: 1px solid var(--border-color); margin-bottom: 1rem;">
                                <div class="user-avatar" style="width: 80px; height: 80px; font-size: 2rem; margin: 0 auto 1rem auto;">
                                    <c:choose>
                                        <c:when test="${not empty jobSeeker.name}">${jobSeeker.name.substring(0, 1).toUpperCase()}</c:when>
                                        <c:otherwise>U</c:otherwise>
                                    </c:choose>
                                </div>
                                <h3 style="font-weight: 700; font-size: 1.25rem;">${jobSeeker.name}</h3>
                                <p style="font-size: 0.85rem; color: var(--text-muted);">${userAccount.email}</p>
                                <span class="badge badge-primary" style="margin-top: 0.5rem;">Job Seeker</span>
                            </div>

                            <div>
                                <h4 style="font-weight: 700; font-size: 0.9rem; margin-bottom: 0.5rem;">Profile Strength</h4>
                                <div style="display: flex; justify-content: space-between; font-size: 0.85rem; font-weight: 600;">
                                    <span>Completion Status</span>
                                    <span>${profileCompletion}%</span>
                                </div>
                                <div class="progress-bar-container">
                                    <div class="progress-bar-fill" style="width: ${profileCompletion}%;"></div>
                                </div>
                            </div>

                            <div style="margin-top: 1.25rem; padding-top: 1rem; border-top: 1px solid var(--border-color);">
                                <h4 style="font-weight: 700; font-size: 0.9rem; margin-bottom: 0.4rem;">Skills Summary</h4>
                                <p style="font-size: 0.82rem; color: var(--text-muted);">
                                    You have <strong>${not empty candidateSkills ? candidateSkills.size() : 0}</strong> skill(s) registered for job matching.
                                </p>
                            </div>
                        </div>

                        <!-- Quick Navigation Card -->
                        <div class="card" style="background: linear-gradient(135deg, #eff6ff, #ffffff);">
                            <h4 style="font-weight: 800; font-size: 0.95rem; color: #1e3a8a; margin-bottom: 0.35rem;">
                                🎯 Smart Match Ready
                            </h4>
                            <p style="font-size: 0.8rem; color: #475569; margin-bottom: 0.75rem;">
                                Your skills directly determine your match percentages on the dashboard.
                            </p>
                            <a href="${pageContext.request.contextPath}/dashboard" class="btn btn-sm btn-primary" style="width: 100%; text-align: center;">
                                View Matched Jobs →
                            </a>
                        </div>
                    </div>

                    <!-- Right Column: Profile Details & Skill Management -->
                    <div style="grid-column: span 2; display: flex; flex-direction: column; gap: 1.5rem;">
                        
                        <!-- 1. SKILL MANAGEMENT SECTION (Requirement 3) -->
                        <div class="card">
                            <div class="card-header">
                                <div>
                                    <h3 class="card-title">🛠️ Candidate Skills &amp; Competencies</h3>
                                    <p style="font-size: 0.8rem; color: var(--text-muted); margin-top: 0.2rem;">
                                        Add, view, and remove skills to power the Explainable Smart Job Matching System.
                                    </p>
                                </div>
                                <span class="badge badge-info" style="font-weight: 800;">
                                    ${not empty candidateSkills ? candidateSkills.size() : 0} Active
                                </span>
                            </div>

                            <!-- Current Candidate Skills Pill List -->
                            <div style="margin-bottom: 1rem;">
                                <label class="form-label" style="font-size: 0.85rem; margin-bottom: 0.5rem;">
                                    Currently Assigned Skills:
                                </label>
                                <c:choose>
                                    <c:when test="${not empty candidateSkills}">
                                        <div style="display: flex; flex-wrap: wrap; gap: 0.4rem; padding: 0.5rem; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 10px;">
                                            <c:forEach var="sk" items="${candidateSkills}">
                                                <div class="skill-pill-editable">
                                                    <span>${sk.skillName}</span>
                                                    <form action="${pageContext.request.contextPath}/profile" method="post" style="display: inline; margin: 0; padding: 0;">
                                                        <input type="hidden" name="action" value="removeSkill" />
                                                        <input type="hidden" name="skillId" value="${sk.id}" />
                                                        <button type="submit" class="skill-remove-btn" title="Remove ${sk.skillName}">✕</button>
                                                    </form>
                                                </div>
                                            </c:forEach>
                                        </div>
                                    </c:when>
                                    <c:otherwise>
                                        <div class="empty-skills-notice">
                                            ⚠️ You haven't added any skills yet! Add skills below to receive accurate job recommendations.
                                        </div>
                                    </c:otherwise>
                                </c:choose>
                            </div>

                            <!-- Add Skill Forms -->
                            <div class="skills-action-bar">
                                <!-- Option A: Select from Master Catalog -->
                                <form action="${pageContext.request.contextPath}/profile" method="post" style="display: flex; gap: 0.5rem; align-items: center; flex: 1; min-width: 250px;">
                                    <input type="hidden" name="action" value="addSkill" />
                                    <select name="skillId" class="form-control" style="font-size: 0.85rem;">
                                        <option value="">-- Choose from Catalog --</option>
                                        <c:forEach var="s" items="${allSkills}">
                                            <option value="${s.id}">${s.skillName}</option>
                                        </c:forEach>
                                    </select>
                                    <button type="submit" class="btn btn-sm btn-primary" style="white-space: nowrap;">
                                        ➕ Add
                                    </button>
                                </form>

                                <!-- Option B: Enter Custom Skill Name -->
                                <form action="${pageContext.request.contextPath}/profile" method="post" style="display: flex; gap: 0.5rem; align-items: center; flex: 1; min-width: 250px;">
                                    <input type="hidden" name="action" value="addSkill" />
                                    <input type="text" name="newSkillName" class="form-control" placeholder="Or type new skill..." style="font-size: 0.85rem;" />
                                    <button type="submit" class="btn btn-sm btn-secondary" style="white-space: nowrap;">
                                        ➕ Create &amp; Add
                                    </button>
                                </form>
                            </div>

                            <!-- Option C: Quick Bulk CSV Edit -->
                            <form id="saveSkillsForm" action="${pageContext.request.contextPath}/profile" method="post" style="margin-top: 1rem;">
                                <input type="hidden" name="action" value="saveSkills" />
                                <div style="background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 8px; padding: 0.75rem;">
                                    <label class="form-label" style="font-size: 0.8rem; color: #475569; margin-bottom: 0.3rem;">
                                        📝 Skills (Comma-separated):
                                    </label>
                                    <div style="display: flex; gap: 0.5rem;">
                                        <input type="text" id="skillsInput" name="skills" class="form-control" 
                                               value="${skillsCsv}"
                                               placeholder="e.g. Java, SQL, Spring Boot, Git, Docker, REST API" style="font-size: 0.85rem;" />
                                        <button type="submit" id="saveSkillsBtn" class="btn btn-sm btn-primary" style="white-space: nowrap;">
                                            Save Skills
                                        </button>
                                    </div>
                                </div>
                            </form>

                            <c:if test="${not empty skillGapRecommendations}">
                                <div style="margin-top: 1rem; background: #fffbeb; border: 1px solid #fde68a; border-radius: 8px; padding: 0.75rem;">
                                    <div style="font-size: 0.8rem; font-weight: 800; color: #92400e; margin-bottom: 0.45rem;">
                                        💡 Recommended Skills to Bridge Active Job Gaps:
                                    </div>
                                    <div style="display: flex; flex-wrap: wrap; gap: 0.45rem;">
                                        <c:forEach var="gap" items="${skillGapRecommendations}" begin="0" end="5">
                                            <form action="${pageContext.request.contextPath}/profile" method="post" style="display: inline; margin: 0;">
                                                <input type="hidden" name="action" value="addSkill" />
                                                <c:choose>
                                                    <c:when test="${gap.skillId > 0}">
                                                        <input type="hidden" name="skillId" value="${gap.skillId}" />
                                                    </c:when>
                                                    <c:otherwise>
                                                        <input type="hidden" name="newSkillName" value="${gap.skillName}" />
                                                    </c:otherwise>
                                                </c:choose>
                                                <button type="submit" class="btn btn-sm btn-outline" style="font-size: 0.75rem; background: #ffffff; border-color: #f59e0b; color: #92400e;" title="Needed by: ${gap.targetJobsSummary}">
                                                    ➕ ${gap.skillName} (${gap.demandJobCount} job<c:if test="${gap.demandJobCount > 1}">s</c:if>)
                                                </button>
                                            </form>
                                        </c:forEach>
                                    </div>
                                </div>
                            </c:if>
                        </div>

                        <!-- 2. Profile Edit Form -->
                        <div class="card">
                            <div class="card-header">
                                <h3 class="card-title">Edit Candidate Information</h3>
                            </div>

                            <form action="${pageContext.request.contextPath}/profile" method="post">
                                <input type="hidden" name="action" value="updateDetails" />
                                <div class="grid-cols-2" style="margin-bottom: 0;">
                                    <div class="form-group">
                                        <label class="form-label">Phone Number</label>
                                        <input type="text" name="phone" class="form-control" placeholder="+1-555-0101" value="${jobSeeker.phone}" />
                                    </div>
                                    <div class="form-group">
                                        <label class="form-label">Location</label>
                                        <input type="text" name="location" class="form-control" placeholder="New York, NY" value="${jobSeeker.location}" />
                                    </div>
                                </div>

                                <div class="form-group">
                                    <label class="form-label">Education History</label>
                                    <input type="text" name="education" class="form-control" placeholder="B.S. Computer Science, Stanford University" value="${jobSeeker.education}" />
                                </div>

                                <div class="form-group">
                                    <label class="form-label">Experience &amp; Expertise</label>
                                    <input type="text" name="experience" class="form-control" placeholder="3 years as Full Stack Java Developer" value="${jobSeeker.experience}" />
                                </div>

                                <div class="form-group">
                                    <label class="form-label">Technical Skills (Comma-separated)</label>
                                    <input type="text" name="skills" class="form-control" placeholder="e.g. Java, SQL, Spring Boot, Git, Python" value="${skillsCsv}" />
                                </div>

                                <div class="form-group">
                                    <label class="form-label">Professional Summary / Bio</label>
                                    <textarea name="bio" class="form-control" placeholder="Passionate software engineer skilled in Java, Spring Boot, JDBC, and SQL...">${jobSeeker.bio}</textarea>
                                </div>

                                <div class="form-group">
                                    <label class="form-label">Resume Document URL / Path</label>
                                    <input type="text" name="resumePath" class="form-control" placeholder="https://resumes.smarthire.com/johndoe_resume.pdf" value="${jobSeeker.resumePath}" />
                                </div>

                                <button type="submit" class="btn btn-primary">
                                    Save Profile Changes
                                </button>
                            </form>
                        </div>
                    </div>
                </div>
            </main>
            
            <jsp:include page="/WEB-INF/views/common/footer.jsp" />
        </div>
    </div>
    <script src="${pageContext.request.contextPath}/js/app.js"></script>
    <script>
        document.addEventListener('DOMContentLoaded', function() {
            var saveForm = document.getElementById('saveSkillsForm');
            var skillsInput = document.getElementById('skillsInput');
            var saveBtn = document.getElementById('saveSkillsBtn');

            if (saveBtn && saveForm && skillsInput) {
                saveBtn.addEventListener('click', function(e) {
                    var val = skillsInput.value ? skillsInput.value.trim() : '';
                    console.log('[SmartHire] Save Skills button clicked. Entered value:', val);
                });

                saveForm.addEventListener('submit', function(e) {
                    var val = skillsInput.value ? skillsInput.value.trim() : '';
                    console.log('[SmartHire] Submitting skills to server:', val);
                });
            }
        });
    </script>
</body>
</html>
