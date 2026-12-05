using System;
using System.Net.Http;
using System.Text.Json;
using System.Threading.Tasks;
using LostSpam;

internal static class Program
{
    private static async Task Main()
    {
        using var http = new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
        var client = new LostSpamClient(http);
        using var activation = await client.ActivateClientAsync(new
        {
            activation_key = "YOUR_ACTIVATION_KEY",
            client_type = "custom",
            client_name = "C# SDK example",
            device_id = "YOUR_STABLE_INSTALLATION_ID",
            domain = "example.com"
        });
        using var result = await client.CheckFormAsync(new
        {
            request_id = Guid.NewGuid().ToString("N"),
            domain = "example.com",
            form_id = "contact",
            fields = new
            {
                email = "john@example.com",
                message = "Hello from the C# SDK example."
            },
            sender_email = "john@example.com",
            message = "Hello from the C# SDK example.",
            source = "csharp-sdk-example"
        });
        Console.WriteLine(JsonSerializer.Serialize(result.RootElement, new JsonSerializerOptions { WriteIndented = true }));
    }
}
