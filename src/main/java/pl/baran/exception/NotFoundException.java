package pl.baran.exception;

import jakarta.validation.constraints.NotBlank;

public class NotFoundException extends RuntimeException {
    public NotFoundException(@NotBlank String s) {
        super(s);
    }
}
