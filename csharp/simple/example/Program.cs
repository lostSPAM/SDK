using System;
using System.Text.Json;
using System.Threading.Tasks;

internal static class Program
{
    private static async Task Main()
    {
        // Replace both placeholders inside LostSpamSimple.cs first.
        using var result = await LostSpamSimple.LostSpamAsync(new
        {
            request_id = Guid.NewGuid().ToString("N"),
            domain = "example.com",
            form_id = "contact",
            fields = new
            {
                email = "john@example.com",
                message = "Hello from the C# simple example."
            },
            sender_email = "john@example.com",
            message = "Hello from the C# simple example.",
            source = "csharp-simple-example"
        });
        Console.WriteLine(JsonSerializer.Serialize(result.RootElement, new JsonSerializerOptions { WriteIndented = true }));
    }
}
