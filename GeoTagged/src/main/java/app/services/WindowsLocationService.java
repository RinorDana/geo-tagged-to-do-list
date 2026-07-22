package app.services;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class WindowsLocationService {
    private static ScheduledExecutorService executor;

    private WindowsLocationService() {
    }

    public interface LocationListener {
        void onLocation(double lat, double lng);

        void onError(String message);
    }

    public static synchronized void startWatching(LocationListener listener) {
        stopWatching();

        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "windows-location-service");
            thread.setDaemon(true);
            return thread;
        });

        executor.scheduleAtFixedRate(() -> {
            try {
                PcLocation location = getCurrentLocation();
                listener.onLocation(location.lat(), location.lng());
            } catch (Exception ex) {
                listener.onError(ex.getMessage());
            }
        }, 0, 30, TimeUnit.SECONDS);
    }

    public static synchronized void stopWatching() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private static PcLocation getCurrentLocation() throws Exception {
        String script = """
                Add-Type -AssemblyName System.Runtime.WindowsRuntime;
                [Windows.Devices.Geolocation.Geolocator,Windows.Devices.Geolocation,ContentType=WindowsRuntime] | Out-Null;
                [Windows.Devices.Geolocation.Geoposition,Windows.Devices.Geolocation,ContentType=WindowsRuntime] | Out-Null;
                $locator = [Windows.Devices.Geolocation.Geolocator]::new();
                $locator.DesiredAccuracyInMeters = 100;
                $op = $locator.GetGeopositionAsync();
                $method = [System.WindowsRuntimeSystemExtensions].GetMethods() |
                    Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.IsGenericMethod } |
                    Select-Object -First 1;
                $task = $method.MakeGenericMethod([Windows.Devices.Geolocation.Geoposition]).Invoke($null, @($op));
                if ($task.Wait(15000)) {
                    $pos = $task.Result.Coordinate.Point.Position;
                    Write-Output ($pos.Latitude.ToString([Globalization.CultureInfo]::InvariantCulture) + ',' + $pos.Longitude.ToString([Globalization.CultureInfo]::InvariantCulture));
                } else {
                    Write-Error 'Location timed out';
                }
                """;

        Process process = new ProcessBuilder(
                "powershell.exe",
                "-NoProfile",
                "-ExecutionPolicy",
                "Bypass",
                "-Command",
                script
        ).redirectErrorStream(true).start();

        String output;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines()
                    .filter(line -> line.contains(","))
                    .findFirst()
                    .orElse("");
        }

        boolean completed = process.waitFor(20, TimeUnit.SECONDS);
        if (!completed) {
            process.destroyForcibly();
            throw new IllegalStateException("Windows location timed out.");
        }

        if (process.exitValue() != 0 || output.isBlank()) {
            throw new IllegalStateException("Windows location is unavailable.");
        }

        String[] parts = output.trim().split(",");
        if (parts.length != 2) {
            throw new IllegalStateException("Windows location returned an unexpected value.");
        }

        return new PcLocation(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
    }

    private record PcLocation(double lat, double lng) {
    }
}
