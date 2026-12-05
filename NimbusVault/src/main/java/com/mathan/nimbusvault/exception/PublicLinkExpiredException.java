
package com.mathan.nimbusvault.exception;

public class PublicLinkExpiredException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PublicLinkExpiredException(String message) {
        super(message);
    }
}
