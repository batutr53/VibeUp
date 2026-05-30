using VibeUp.Application.Common;

namespace VibeUp.Tests;

public sealed class GooglePolylineHelperTests
{
    [Fact]
    public void Decode_ReturnsPointsForEncodedPolyline()
    {
        var points = GooglePolylineHelper.Decode("_p~iF~ps|U_ulLnnqC_mqNvxq`@");
        Assert.NotEmpty(points);
    }

    [Fact]
    public void MinDistanceToPolylineMeters_ReturnsZeroForPointOnRoute()
    {
        var encoded = "_p~iF~ps|U_ulLnnqC_mqNvxq`@";
        var points = GooglePolylineHelper.Decode(encoded);
        var first = points[0];
        var distance = GooglePolylineHelper.MinDistanceToPolylineMeters(first.Lat, first.Lng, encoded);
        Assert.True(distance < 5);
    }
}
