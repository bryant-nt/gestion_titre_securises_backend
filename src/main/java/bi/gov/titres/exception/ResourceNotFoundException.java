package bi.gov.titres.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String ressource, Object id) {
        super(ressource + " introuvable (id : " + id + ")", HttpStatus.NOT_FOUND);
    }
}
