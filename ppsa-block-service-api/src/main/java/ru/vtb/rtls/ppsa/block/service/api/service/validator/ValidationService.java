package ru.vtb.rtls.ppsa.block.service.api.service.validator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Validator;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ValidationService {
  private final Validator validator;

  public <T> String validateDto(T dto) {
    BeanPropertyBindingResult validationErrors = new BeanPropertyBindingResult(dto, dto.getClass().getSimpleName());
    validator.validate(dto, validationErrors);
    if (!validationErrors.getFieldErrors().isEmpty()) {
      return validationErrors.getFieldErrors().stream()
          .map(e -> e.getField() + ": " + e.getDefaultMessage())
          .collect(Collectors.joining("\n"));
    }
    return null;
  }
}
