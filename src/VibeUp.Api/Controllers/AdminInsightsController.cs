using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using VibeUp.Application.Abstractions;
using VibeUp.Contracts.Common;
using VibeUp.Contracts.Requests;
using VibeUp.Contracts.Responses;

namespace VibeUp.Api.Controllers;

[Authorize(Roles = "Admin")]
[Route("api/admin/insights")]
public sealed class AdminInsightsController : BaseApiController
{
    private readonly IAdminInsightsService _service;
    public AdminInsightsController(IAdminInsightsService service) => _service = service;
    [HttpGet("payments")]
    public async Task<ActionResult<ApiResponse<PagedResponse<AdminPaymentTransactionResponse>>>> Payments([FromQuery] int page=1,[FromQuery] int pageSize=20,CancellationToken ct=default)
        => OkResponse((await _service.GetPaymentTransactionsAsync(page,pageSize,ct)).ToResponse(),"Odeme hareketleri getirildi");
    [HttpGet("payments/{id:guid}")]
    public async Task<ActionResult<ApiResponse<AdminPaymentDetailResponse>>> Payment(Guid id,CancellationToken ct)
        => OkResponse(await _service.GetPaymentTransactionAsync(id,ct),"Odeme detayi getirildi");
    [HttpPost("payments/{id:guid}/refresh-provider")]
    public async Task<ActionResult<ApiResponse<AdminPaymentDetailResponse>>> RefreshPayment(Guid id,CancellationToken ct)
        => OkResponse(await _service.RefreshPaymentTransactionAsync(id,ct),"TRPOS odeme durumu yenilendi");
    [HttpGet("trust-appeals")]
    public async Task<ActionResult<ApiResponse<PagedResponse<TrustScoreAppealResponse>>>> Appeals([FromQuery] int page=1,[FromQuery] int pageSize=20,[FromQuery] string? status=null,CancellationToken ct=default)
        => OkResponse((await _service.GetTrustScoreAppealsAsync(page,pageSize,status,ct)).ToResponse(),"Itirazlar getirildi");
    [HttpPost("trust-appeals/{id:guid}/resolve")]
    public async Task<ActionResult<ApiResponse<TrustScoreAppealResponse>>> Resolve(Guid id,[FromBody] AdminResolveTrustScoreAppealRequest request,CancellationToken ct)
        => OkResponse(await _service.ResolveTrustScoreAppealAsync(id,request,ct),"Itiraz kapatildi");
    [HttpPost("users/{userId:guid}/trust-score")]
    public async Task<ActionResult<ApiResponse<TrustScoreSummaryResponse>>> Adjust(Guid userId,[FromBody] AdminAdjustTrustScoreRequest request,CancellationToken ct)
        => OkResponse(await _service.AdjustTrustScoreAsync(userId,request,ct),"Guven puani guncellendi");
}
