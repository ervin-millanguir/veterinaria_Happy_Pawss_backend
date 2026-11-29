package cl.duoc.clinica;
class ApiProblem extends RuntimeException {
    final int status;
    ApiProblem(int status,String message) { super(message); this.status=status; }
}
