package br.edu.ads.easyschedule.exception;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.BindException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@ControllerAdvice
public class GlobalExceptionHandler {
 @ExceptionHandler(RegraNegocioException.class)
 public ModelAndView regra(RegraNegocioException e) { return erro(e.getMessage(),HttpStatus.BAD_REQUEST); }
 @ExceptionHandler(BindException.class)
 public ModelAndView validacao(BindException e) {
  String mensagem=e.getBindingResult().getFieldErrors().stream().map(f->f.getField()+": "+f.getDefaultMessage()).collect(java.util.stream.Collectors.joining("; "));
  return erro("Confira os campos: "+mensagem,HttpStatus.BAD_REQUEST);
 }
 @ExceptionHandler(MethodArgumentTypeMismatchException.class)
 public ModelAndView tipo(Exception e) { return erro("Parâmetro inválido. Confira os dados informados.",HttpStatus.BAD_REQUEST); }
 @ExceptionHandler(DataIntegrityViolationException.class)
 public ModelAndView integridade(Exception e) { return erro("E-mail já cadastrado ou dados vinculados inválidos.",HttpStatus.CONFLICT); }
 private ModelAndView erro(String mensagem,HttpStatus status) { ModelAndView m=new ModelAndView("erro"); m.addObject("mensagem",mensagem); m.setStatus(status); return m; }
}
