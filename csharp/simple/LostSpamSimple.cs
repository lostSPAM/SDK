using System;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.Json;
using System.Threading;
using System.Threading.Tasks;

public static class LostSpamSimple
{
    public static async Task<JsonDocument> LostSpamAsync(object payload, CancellationToken cancellationToken = default)
    {
        const string apiUrl = "https://lostspam.com/api/v1";
        const string apiKey = "YOUR_ACTIVATION_KEY";
        const string deviceId = "YOUR_STABLE_INSTALLATION_ID";
        using var http = new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
        using var activationResponse = await http.PostAsJsonAsync(apiUrl + "/auth/activate", new
        {
            activation_key = apiKey,
            client_type = "custom",
            client_name = "C# simple integration",
            device_id = deviceId
        }, cancellationToken);
        var activationText = await activationResponse.Content.ReadAsStringAsync(cancellationToken);
        if (!activationResponse.IsSuccessStatusCode) throw new InvalidOperationException(activationText);
        using var activation = JsonDocument.Parse(activationText);
        var token = activation.RootElement.GetProperty("tokens").GetProperty("accessToken").GetString();
        if (string.IsNullOrEmpty(token)) throw new InvalidOperationException("LostSpam activation did not return an access token.");
        using var request = new HttpRequestMessage(HttpMethod.Post, apiUrl + "/form/check") { Content = JsonContent.Create(payload) };
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        using var response = await http.SendAsync(request, cancellationToken);
        var responseText = await response.Content.ReadAsStringAsync(cancellationToken);
        if (!response.IsSuccessStatusCode) throw new InvalidOperationException(responseText);
        return JsonDocument.Parse(responseText);
    }
}
