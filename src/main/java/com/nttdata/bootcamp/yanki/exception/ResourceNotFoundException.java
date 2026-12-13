package com.nttdata.bootcamp.yanki.exception;

/** Se lanza cuando el recurso solicitado no existe (HTTP 404). */
public class ResourceNotFoundException extends RuntimeException {

  /** Crea la excepción con un mensaje descriptivo. */
  public ResourceNotFoundException(String message) {
    super(message);
  }
}
