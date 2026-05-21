using VibeUp.Application.Abstractions;
using VibeUp.Domain.Common;
using Microsoft.EntityFrameworkCore;

namespace VibeUp.Persistence.Repositories;

public sealed class GenericRepository<T> : IRepository<T> where T : BaseEntity
{
    private readonly VibeUpDbContext _dbContext;

    public GenericRepository(VibeUpDbContext dbContext)
    {
        _dbContext = dbContext;
    }

    public Task<T?> GetByIdAsync(Guid id, CancellationToken cancellationToken = default)
        => _dbContext.Set<T>().FirstOrDefaultAsync(x => x.Id == id, cancellationToken);

    public Task AddAsync(T entity, CancellationToken cancellationToken = default)
        => _dbContext.Set<T>().AddAsync(entity, cancellationToken).AsTask();

    public void Update(T entity) => _dbContext.Set<T>().Update(entity);

    public void Delete(T entity) => _dbContext.Set<T>().Remove(entity);

    public IQueryable<T> Query() => _dbContext.Set<T>();
}
