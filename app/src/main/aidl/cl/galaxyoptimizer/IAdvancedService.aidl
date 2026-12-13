package cl.galaxyoptimizer;
interface IAdvancedService {
    String execute(String action, String key, String value) = 1;
    void destroy() = 16777114;
}
