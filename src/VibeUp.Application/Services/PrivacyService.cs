using VibeUp.Application.Abstractions;
using VibeUp.Domain.Entities;
using VibeUp.Domain.Enums;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Application.Services;

public sealed class PrivacyService : IPrivacyService
{
    private readonly ISocialGraphService _socialGraph;
    private readonly IRepository<UserBlock> _blocks;

    public PrivacyService(ISocialGraphService socialGraph, IRepository<UserBlock> blocks)
    {
        _socialGraph = socialGraph;
        _blocks = blocks;
    }

    public async Task<ProfilePermissionsSnapshot> GetProfilePermissionsAsync(
        Guid? viewerUserId,
        User owner,
        CancellationToken cancellationToken = default)
    {
        var isOwnProfile = viewerUserId == owner.Id;
        var blockedByMe = viewerUserId.HasValue &&
            await IsBlockedByMeAsync(viewerUserId.Value, owner.Id, cancellationToken);
        var blockedMe = viewerUserId.HasValue &&
            await IsBlockedMeAsync(viewerUserId.Value, owner.Id, cancellationToken);

        if ((blockedByMe || blockedMe) && !isOwnProfile)
        {
            return ProfilePermissionsSnapshot.Blocked(blockedByMe, blockedMe);
        }

        var canViewProfile = isOwnProfile || await _socialGraph.CanViewAsync(
            viewerUserId, owner.Id, owner.ProfileVisibility.ToString(), cancellationToken);

        var canViewPosts = canViewProfile;
        if (canViewPosts && !isOwnProfile)
        {
            canViewPosts = await _socialGraph.CanViewAsync(
                viewerUserId, owner.Id, owner.DefaultPostVisibility.ToString(), cancellationToken);
        }

        var canViewStories = canViewProfile;
        if (canViewStories && !isOwnProfile)
        {
            canViewStories = await _socialGraph.CanViewAsync(
                viewerUserId, owner.Id, owner.DefaultStoryVisibility.ToString(), cancellationToken);
        }

        var canViewJoinedEvents = canViewProfile && (isOwnProfile || await _socialGraph.CanViewAsync(
            viewerUserId, owner.Id, owner.JoinedEventsVisibility.ToString(), cancellationToken));
        var canViewCreatedEvents = canViewProfile && (isOwnProfile || await _socialGraph.CanViewAsync(
            viewerUserId, owner.Id, owner.CreatedEventsVisibility.ToString(), cancellationToken));

        var canMessage = viewerUserId.HasValue && !isOwnProfile &&
            await _socialGraph.CanMessageAsync(viewerUserId.Value, owner.Id, cancellationToken);

        return new ProfilePermissionsSnapshot
        {
            CanViewProfile = canViewProfile,
            CanViewPosts = canViewPosts,
            CanViewStories = canViewStories,
            CanViewJoinedEvents = canViewJoinedEvents,
            CanViewCreatedEvents = canViewCreatedEvents,
            CanSendMessage = canMessage,
            CanViewOnlineStatus = canViewProfile && (isOwnProfile || owner.ShowOnlineStatus),
            CanViewReadReceipt = canViewProfile && (isOwnProfile || owner.ShowReadReceipts),
            IsPrivate = owner.ProfileVisibility != SocialVisibility.Public,
            IsBlockedByMe = blockedByMe,
            HasBlockedMe = blockedMe
        };
    }

    public Task<bool> CanViewPostAsync(Guid? viewerUserId, Guid authorUserId, SocialVisibility postVisibility, CancellationToken cancellationToken = default)
        => CanViewContentAsync(viewerUserId, authorUserId, postVisibility, cancellationToken);

    public Task<bool> CanViewStoryAsync(Guid? viewerUserId, Guid authorUserId, SocialVisibility storyVisibility, CancellationToken cancellationToken = default)
        => CanViewContentAsync(viewerUserId, authorUserId, storyVisibility, cancellationToken);

    private async Task<bool> CanViewContentAsync(
        Guid? viewerUserId,
        Guid authorUserId,
        SocialVisibility visibility,
        CancellationToken cancellationToken)
    {
        if (viewerUserId == authorUserId)
        {
            return true;
        }

        if (viewerUserId.HasValue &&
            await _socialGraph.IsBlockedEitherWayAsync(viewerUserId.Value, authorUserId, cancellationToken))
        {
            return false;
        }

        return await _socialGraph.CanViewAsync(viewerUserId, authorUserId, visibility.ToString(), cancellationToken);
    }

    private Task<bool> IsBlockedByMeAsync(Guid viewerUserId, Guid ownerUserId, CancellationToken cancellationToken)
        => _blocks.Query().AsNoTracking().AnyAsync(
            x => x.BlockerUserId == viewerUserId && x.BlockedUserId == ownerUserId, cancellationToken);

    private Task<bool> IsBlockedMeAsync(Guid viewerUserId, Guid ownerUserId, CancellationToken cancellationToken)
        => _blocks.Query().AsNoTracking().AnyAsync(
            x => x.BlockerUserId == ownerUserId && x.BlockedUserId == viewerUserId, cancellationToken);
}
