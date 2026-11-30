package br.edu.taskmanager.exception;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import java.time.Instant; import java.util.Arrays; import java.util.LinkedHashMap; import java.util.Map; import java.util.stream.Collectors;
import org.springframework.http.*; import org.springframework.http.converter.HttpMessageNotReadableException; import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.web.bind.annotation.*; import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@RestControllerAdvice
public class GlobalExceptionHandler {
 @ExceptionHandler(TaskNotFoundException.class)
 ResponseEntity<ApiError> notFound(TaskNotFoundException ex){return ResponseEntity.status(404).body(new ApiError(Instant.now(),404,ex.getMessage(),Map.of()));}
 @ExceptionHandler(MethodArgumentNotValidException.class)
 ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex){Map<String,String> errors=new LinkedHashMap<>();ex.getBindingResult().getFieldErrors().forEach(e->errors.putIfAbsent(e.getField(),e.getDefaultMessage()));return ResponseEntity.badRequest().body(new ApiError(Instant.now(),400,"Dados inválidos",errors));}
 // JSON malformado ou valor fora do enum (ex.: "priority":"URGENT") -> 400 no mesmo formato ApiError, sem detalhes internos.
 @ExceptionHandler(HttpMessageNotReadableException.class)
 ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex){
  Map<String,String> errors=new LinkedHashMap<>();
  if(ex.getCause() instanceof InvalidFormatException ife && ife.getTargetType()!=null && ife.getTargetType().isEnum() && !ife.getPath().isEmpty()){
   String field=ife.getPath().get(ife.getPath().size()-1).getFieldName();
   errors.put(field,"valores aceitos: "+enumValues(ife.getTargetType()));
  }
  return ResponseEntity.badRequest().body(new ApiError(Instant.now(),400,"Corpo da requisição inválido",errors));
 }
 // Parâmetro de URL com tipo errado (ex.: ?status=FOO ou /api/tasks/abc) -> 400 em vez de erro genérico.
 @ExceptionHandler(MethodArgumentTypeMismatchException.class)
 ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex){
  Map<String,String> errors=new LinkedHashMap<>();
  Class<?> type=ex.getRequiredType();
  errors.put(ex.getName(),type!=null&&type.isEnum()?"valores aceitos: "+enumValues(type):"valor inválido");
  return ResponseEntity.badRequest().body(new ApiError(Instant.now(),400,"Parâmetro inválido: "+ex.getName(),errors));
 }
 private static String enumValues(Class<?> type){return Arrays.stream(type.getEnumConstants()).map(Object::toString).collect(Collectors.joining(", "));}
}
