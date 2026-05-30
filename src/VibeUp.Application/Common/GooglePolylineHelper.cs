namespace VibeUp.Application.Common;

public static class GooglePolylineHelper
{
    public static IReadOnlyList<(decimal Lat, decimal Lng)> Decode(string encoded)
    {
        if (string.IsNullOrWhiteSpace(encoded))
        {
            return Array.Empty<(decimal, decimal)>();
        }

        var poly = new List<(decimal Lat, decimal Lng)>();
        var index = 0;
        var lat = 0;
        var lng = 0;

        while (index < encoded.Length)
        {
            lat += ReadComponent(encoded, ref index);
            lng += ReadComponent(encoded, ref index);
            poly.Add((lat / 1e5m, lng / 1e5m));
        }

        return poly;
    }

    public static double MinDistanceToPolylineMeters(decimal lat, decimal lng, string encodedPolyline)
    {
        var points = Decode(encodedPolyline);
        if (points.Count == 0)
        {
            return double.MaxValue;
        }

        if (points.Count == 1)
        {
            return HaversineMeters(lat, lng, points[0].Lat, points[0].Lng);
        }

        var min = double.MaxValue;
        for (var i = 0; i < points.Count - 1; i++)
        {
            min = Math.Min(min, DistancePointToSegmentMeters(lat, lng, points[i], points[i + 1]));
        }

        return min;
    }

    private static int ReadComponent(string encoded, ref int index)
    {
        var result = 0;
        var shift = 0;
        int value;
        do
        {
            value = encoded[index++] - 63;
            result |= (value & 0x1f) << shift;
            shift += 5;
        } while (value >= 0x20);

        return (result & 1) != 0 ? ~(result >> 1) : result >> 1;
    }

    private static double DistancePointToSegmentMeters(
        decimal lat,
        decimal lng,
        (decimal Lat, decimal Lng) start,
        (decimal Lat, decimal Lng) end)
    {
        var startDistance = HaversineMeters(lat, lng, start.Lat, start.Lng);
        var endDistance = HaversineMeters(lat, lng, end.Lat, end.Lng);
        var segmentLength = HaversineMeters(start.Lat, start.Lng, end.Lat, end.Lng);
        if (segmentLength <= 1)
        {
            return Math.Min(startDistance, endDistance);
        }

        var t = ((double)(lat - start.Lat) * (double)(end.Lat - start.Lat) + (double)(lng - start.Lng) * (double)(end.Lng - start.Lng))
            / (Math.Pow((double)(end.Lat - start.Lat), 2) + Math.Pow((double)(end.Lng - start.Lng), 2));
        t = Math.Clamp(t, 0, 1);
        var projectedLat = start.Lat + (decimal)t * (end.Lat - start.Lat);
        var projectedLng = start.Lng + (decimal)t * (end.Lng - start.Lng);
        return HaversineMeters(lat, lng, projectedLat, projectedLng);
    }

    private static double HaversineMeters(decimal lat1, decimal lng1, decimal lat2, decimal lng2)
    {
        const double earthRadius = 6371000d;
        var dLat = DegreesToRadians((double)(lat2 - lat1));
        var dLng = DegreesToRadians((double)(lng2 - lng1));
        var a = Math.Sin(dLat / 2) * Math.Sin(dLat / 2)
            + Math.Cos(DegreesToRadians((double)lat1)) * Math.Cos(DegreesToRadians((double)lat2))
            * Math.Sin(dLng / 2) * Math.Sin(dLng / 2);
        return earthRadius * 2 * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1 - a));
    }

    private static double DegreesToRadians(double degrees) => degrees * Math.PI / 180d;
}
