package pl.baran.exception;

import io.micronaut.context.annotation.Requires;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Produces;
import io.micronaut.http.server.exceptions.ExceptionHandler;
import jakarta.inject.Singleton;

public final class ApiExceptionHandlers {

    private ApiExceptionHandlers() {
    }

    @Produces
    @Singleton
    @Requires(classes = BadRequesException.class)
    public static class BadRequest implements ExceptionHandler<BadRequesException, HttpResponse<String>> {
        @Override
        public HttpResponse<String> handle(HttpRequest request, BadRequesException exception) {
            return HttpResponse.badRequest(exception.getMessage());
        }
    }

    @Produces
    @Singleton
    @Requires(classes = NotFoundException.class)
    public static class NotFound implements ExceptionHandler<NotFoundException, HttpResponse<String>> {
        @Override
        public HttpResponse<String> handle(HttpRequest request, NotFoundException exception) {
            return HttpResponse.notFound(exception.getMessage());
        }
    }
}
