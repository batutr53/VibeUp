using Microsoft.EntityFrameworkCore;
using VibeUp.Contracts.Requests;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;

namespace VibeUp.Tests;

public sealed class AdminModerationFlowTests
{
    [Fact]
    public async Task UpdateComplaintStatus_WritesAdminAuditLog()
    {
        var reporterId = Guid.NewGuid();
        var adminId = Guid.NewGuid();
        var targetId = Guid.NewGuid();
        var currentUser = new MutableTestCurrentUserService(reporterId, nameof(UserRole.User));
        var dbContext = TestInfrastructure.CreateDbContext(currentUser);

        var reporter = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        reporter.Id = reporterId;
        var target = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.User));
        target.Id = targetId;
        var admin = TestInfrastructure.SeedUser(dbContext, nameof(UserRole.Admin));
        admin.Id = adminId;
        await dbContext.SaveChangesAsync();

        var complaintService = TestInfrastructure.CreateComplaintService(dbContext, currentUser);
        var complaint = await complaintService.CreateAsync(new CreateComplaintRequest
        {
            TargetUserId = targetId,
            TargetType = ReportTargetType.User.ToString(),
            Reason = "Spam",
            Description = "Repeated unsolicited messages."
        });

        currentUser.SetUser(adminId, nameof(UserRole.Admin));
        var updated = await complaintService.UpdateStatusForAdminAsync(complaint.Id, new UpdateComplaintStatusRequest
        {
            Status = ComplaintStatus.Resolved.ToString(),
            Note = "User warned."
        });

        Assert.Equal(ComplaintStatus.Resolved.ToString(), updated.Status);

        var auditLog = await dbContext.AdminAuditLogs.SingleAsync(x => x.TargetId == complaint.Id);
        Assert.Equal("ComplaintStatusUpdated", auditLog.Action);
        Assert.Equal(adminId, auditLog.AdminUserId);
        Assert.Equal("Complaint", auditLog.TargetType);
        Assert.Contains("Resolved", auditLog.Summary);
    }
}
