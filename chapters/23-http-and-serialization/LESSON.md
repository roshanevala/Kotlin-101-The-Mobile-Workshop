# Lesson 23 Did the server really send an empty feed?

Suppose the study feed comes back empty just before your commute. An empty schedule can be good news. A lost connection calls for a different message. By the end of this lesson you’ll be able to trace the difference from an HTTP exchange to a Kotlin result. You’ll use the shared source sets from Chapter 19 and the suspending functions from Chapter 10.

## Read the envelope before opening it

HTTP lets a client request a resource at a URL. The method `GET` asks to read that resource. A request can say `Accept: application/json` to tell the server which representation the client understands. A response has a numeric status, headers, and sometimes a body. The response header `Content-Type: application/json` describes the format of the body the server actually supplied. [HTTP semantics](https://www.rfc-editor.org/rfc/rfc9110.html)

In the workshop the base URL ends in `/v1/`. Here is the request the fake server should see, shown in HTTP/1.1 form.

```http
GET /v1/lessons HTTP/1.1
Host: study.example.test
Accept: application/json
```

Consider two replies to the same request.

| Response | What you know before decoding |
| --- | --- |
| `200 OK` with a JSON body | The server reports success. Read the feed and see how many lessons it contains. |
| `503 Service Unavailable` with an HTML maintenance page | The server reports a temporary failure. Its status already explains why the feed is unavailable. |

Now suppose the phone loses its connection before it gets any response. What status could you read then? There may be none. Inventing a status would make the transport failure indistinguishable from a reply sent by the server.

## Translate the body into a lesson

JSON represents data with objects, arrays, strings and numbers. Writing a Kotlin value as JSON is *serialization*. Reading JSON into a Kotlin value is *deserialization*. A *data transfer object* (DTO) describes the shape exchanged with the server. The `@Serializable` annotation lets the Kotlin serialization plugin generate code that reads those fields. Ktor's `ContentNegotiation` plugin uses the response media type and the requested Kotlin type to choose its converter. [Kotlin serialization](https://kotlinlang.org/docs/serialization.html) · [Ktor content negotiation](https://ktor.io/docs/client-serialization.html)

Here is one feed body. Each pair of braces encloses an object. The square brackets contain an ordered list of lessons.

```json
{"lessons":[{"id":"k1","title":"  Loops  ","estimated_minutes":12}]}
```

The call `response.body<StudyFeedDto>()` asks Ktor to decode that body into the envelope type inside the angle brackets. The wire name `estimated_minutes` belongs to the server. The DTO uses `@SerialName` to connect that spelling to a Kotlin property. Study Lab uses `StudyLesson("k1", "Loops", 12)`. The mapping step keeps the ID, trims the title, and checks the duration. A title made entirely of spaces is a valid JSON string, but trimming it leaves nothing to show a reader. A valid empty feed has its own representation, `{"lessons":[]}`. Because the list is present, decoding it succeeds. [Feed DTOs and domain values](../../mobile/shared/src/commonMain/kotlin/StudyFeed.kt)

## Change who performs the request

Ktor's `HttpClient` builds a request. Its *engine* carries out the exchange. The shared module keeps the request, decoder, and mapping rules in common Kotlin. Its Android engine uses `HttpURLConnection`. The Darwin engine uses Apple’s `NSURLSession`. An owner can reuse its client across loads and close it when finished. [Ktor engines](https://ktor.io/docs/client-engines.html) · [Client lifetime](https://ktor.io/docs/client-create-and-configure.html)

In a common test, `MockEngine` receives the request and lets a handler choose the response. Hand it a real JSON string with a status and content type. This still exercises the request builder, response handling, JSON converter, and mapping. The engine can also throw an exception when you want to simulate a connection that never delivered a response. [Ktor client testing](https://ktor.io/docs/client-testing.html)

## Decide who stopped waiting

The client sets two five-second limits. The request deadline covers the whole call. The socket timeout limits how long the engine waits for more data. For example, a server can accept the connection and then go silent before sending its headers. A timeout result lets the caller offer another attempt. A coroutine cancellation means its owner has stopped the work, perhaps because the user left the screen. Allow that cancellation to propagate to the owner. A catch-all that returns empty content for every exception can turn both events into a claim that there were no lessons today. [Study Lab client configuration](../../mobile/shared/src/commonMain/kotlin/StudyHttpClient.kt) · [Ktor timeouts](https://ktor.io/docs/client-timeout.html)

[Try the workshop](WORKSHOP.md)
