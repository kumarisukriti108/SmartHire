<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Candidate Applicants - SmartHire</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
    <div class="app-container">
        <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />
        
        <div class="app-main">
            <jsp:include page="/WEB-INF/views/common/header.jsp" />
            
            <main class="content-body">
                <c:if test="${not empty sessionScope.applicantsSuccessMessage}">
                    <div class="alert alert-success alert-auto-dismiss">
                        <span>✓</span> ${sessionScope.applicantsSuccessMessage}
                    </div>
                    <% session.removeAttribute("applicantsSuccessMessage"); %>
                </c:if>

                <c:if test="${not empty sessionScope.applicantsErrorMessage}">
                    <div class="alert alert-danger alert-auto-dismiss">
                        <span>⚠️</span> ${sessionScope.applicantsErrorMessage}
                    </div>
                    <% session.removeAttribute("applicantsErrorMessage"); %>
                </c:if>

                <div class="card">
                    <div class="card-header">
                        <h3 class="card-title">Applicant Review Table</h3>
                        <c:if test="${not empty selectedJobId}">
                            <a href="${pageContext.request.contextPath}/applicants" class="btn btn-sm btn-outline">View All Jobs' Applicants</a>
                        </c:if>
                    </div>

                    <c:choose>
                        <c:when test="${not empty candidateMatches}">
                            <div class="table-responsive">
                                <table class="table">
                                    <thead>
                                        <tr>
                                            <th>Rank / App ID</th>
                                            <th>Candidate</th>
                                            <th>Match %</th>
                                            <th>Matched Skills</th>
                                            <th>Missing Skills</th>
                                            <th>Current Status</th>
                                            <th>Update Status</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="cand" items="${candidateMatches}" varStatus="loop">
                                            <tr>
                                                <td>
                                                    <span class="badge badge-primary">#${loop.index + 1}</span>
                                                    <span style="font-size: 0.75rem; color: #64748b; display: block; margin-top: 0.2rem;">App #${cand.applicationId}</span>
                                                </td>
                                                <td>
                                                    <div style="font-weight: 800; color: #0f172a;">${cand.candidateName}</div>
                                                    <div style="font-size: 0.72rem; color: #64748b;">
                                                        ${cand.candidateIdentifier}
                                                        <c:if test="${not empty cand.candidateLocation}"> • ${cand.candidateLocation}</c:if>
                                                    </div>
                                                    <c:if test="${not empty cand.jobTitle}">
                                                        <div style="font-size: 0.72rem; color: #2563eb; font-weight: 600; margin-top: 0.15rem;">
                                                            💼 ${cand.jobTitle}
                                                        </div>
                                                    </c:if>
                                                </td>
                                                <td>
                                                    <c:choose>
                                                        <c:when test="${cand.percentageApplicable}">
                                                            <div class="match-score-indicator ${cand.matchPercentage >= 75 ? 'high' : (cand.matchPercentage >= 50 ? 'medium' : 'low')}">
                                                                <span>${cand.matchPercentage}%</span>
                                                            </div>
                                                            <div style="font-size: 0.68rem; color: #64748b; margin-top: 0.15rem;">
                                                                (${cand.matchedSkillsCount}/${cand.totalRequiredSkillsCount})
                                                            </div>
                                                        </c:when>
                                                        <c:otherwise>
                                                            <div class="match-score-indicator none" title="${cand.matchMessage}">
                                                                <span>N/A</span>
                                                            </div>
                                                            <div style="font-size: 0.68rem; color: #64748b; margin-top: 0.15rem;">
                                                                ${cand.matchMessage}
                                                            </div>
                                                        </c:otherwise>
                                                    </c:choose>
                                                </td>
                                                <td>
                                                    <div style="display: flex; flex-wrap: wrap; gap: 0.25rem;">
                                                        <c:choose>
                                                            <c:when test="${not empty cand.matchedSkills}">
                                                                <c:forEach var="ms" items="${cand.matchedSkills}">
                                                                    <span class="skill-tag-matched">✓ ${ms}</span>
                                                                </c:forEach>
                                                            </c:when>
                                                            <c:otherwise>
                                                                <span style="font-size: 0.72rem; color: #94a3b8; font-style: italic;">(None matched)</span>
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </div>
                                                </td>
                                                <td>
                                                    <div style="display: flex; flex-wrap: wrap; gap: 0.25rem;">
                                                        <c:choose>
                                                            <c:when test="${not empty cand.missingSkills}">
                                                                <c:forEach var="mis" items="${cand.missingSkills}">
                                                                    <span class="skill-tag-missing">✕ ${mis}</span>
                                                                </c:forEach>
                                                            </c:when>
                                                            <c:otherwise>
                                                                <span style="font-size: 0.72rem; color: #15803d; font-weight: 700;">✓ Full Match</span>
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </div>
                                                </td>
                                                <td>
                                                    <span class="badge badge-${cand.applicationStatus == 'SHORTLISTED' ? 'primary' : (cand.applicationStatus == 'REJECTED' ? 'danger' : 'info')}">
                                                        ${cand.applicationStatus}
                                                    </span>
                                                </td>
                                                <td>
                                                    <form action="${pageContext.request.contextPath}/applicants" method="post" style="display: flex; gap: 0.5rem;">
                                                        <input type="hidden" name="applicationId" value="${cand.applicationId}" />
                                                        <c:if test="${not empty selectedJobId}">
                                                            <input type="hidden" name="jobId" value="${selectedJobId}" />
                                                        </c:if>
                                                        <select name="status" class="form-control" style="padding: 0.2rem 0.5rem; font-size: 0.8rem; width: 140px;">
                                                            <option value="UNDER_REVIEW" ${cand.applicationStatus == 'UNDER_REVIEW' ? 'selected' : ''}>Under Review</option>
                                                            <option value="SHORTLISTED" ${cand.applicationStatus == 'SHORTLISTED' ? 'selected' : ''}>Shortlist</option>
                                                            <option value="INTERVIEW" ${cand.applicationStatus == 'INTERVIEW' ? 'selected' : ''}>Schedule Interview</option>
                                                            <option value="SELECTED" ${cand.applicationStatus == 'SELECTED' ? 'selected' : ''}>Select / Hire</option>
                                                            <option value="REJECTED" ${cand.applicationStatus == 'REJECTED' ? 'selected' : ''}>Reject</option>
                                                        </select>
                                                        <button type="submit" class="btn btn-sm btn-primary">Update</button>
                                                    </form>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:when>
                        <c:when test="${not empty applications}">
                            <div class="table-responsive">
                                <table class="table">
                                    <thead>
                                        <tr>
                                            <th>App ID</th>
                                            <th>Job ID</th>
                                            <th>Candidate ID</th>
                                            <th>Match %</th>
                                            <th>Applied Date</th>
                                            <th>Current Status</th>
                                            <th>Update Status</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="app" items="${applications}">
                                            <tr>
                                                <td>#${app.id}</td>
                                                <td>Job #${app.jobId}</td>
                                                <td>Candidate #${app.jobSeekerId}</td>
                                                <td><span class="badge badge-info">${app.matchPercentage}%</span></td>
                                                <td>${app.appliedAt.toLocalDate()}</td>
                                                <td>
                                                    <span class="badge badge-${app.status == 'SHORTLISTED' ? 'primary' : (app.status == 'REJECTED' ? 'danger' : 'info')}">
                                                        ${app.status}
                                                    </span>
                                                </td>
                                                <td>
                                                    <form action="${pageContext.request.contextPath}/applicants" method="post" style="display: flex; gap: 0.5rem;">
                                                        <input type="hidden" name="applicationId" value="${app.id}" />
                                                        <c:if test="${not empty selectedJobId}">
                                                            <input type="hidden" name="jobId" value="${selectedJobId}" />
                                                        </c:if>
                                                        <select name="status" class="form-control" style="padding: 0.2rem 0.5rem; font-size: 0.8rem; width: 140px;">
                                                            <option value="UNDER_REVIEW" ${app.status == 'UNDER_REVIEW' ? 'selected' : ''}>Under Review</option>
                                                            <option value="SHORTLISTED" ${app.status == 'SHORTLISTED' ? 'selected' : ''}>Shortlist</option>
                                                            <option value="INTERVIEW" ${app.status == 'INTERVIEW' ? 'selected' : ''}>Schedule Interview</option>
                                                            <option value="SELECTED" ${app.status == 'SELECTED' ? 'selected' : ''}>Select / Hire</option>
                                                            <option value="REJECTED" ${app.status == 'REJECTED' ? 'selected' : ''}>Reject</option>
                                                        </select>
                                                        <button type="submit" class="btn btn-sm btn-primary">Update</button>
                                                    </form>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </c:when>
                        <c:otherwise>
                            <div class="empty-state">
                                <div class="empty-icon">👥</div>
                                <h3 class="empty-title">No Candidate Applicants</h3>
                                <p class="empty-description">No candidates have applied for your vacancies yet.</p>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </main>
            
            <jsp:include page="/WEB-INF/views/common/footer.jsp" />
        </div>
    </div>
    <script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
