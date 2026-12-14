import org.apache.ofbiz.service.ModelService
import org.apache.ofbiz.service.ServiceUtil

def executeService() {
    String serviceName = parameters.serviceName
    Map<String, Object> inputPayload = (parameters.payload ?: [:]) as Map<String, Object>

    // 1. Validate that the requested ERP service exists in OFBiz DispatchContext
    ModelService modelService = dctx.getModelService(serviceName)
    if (!modelService) {
        return ServiceUtil.returnError("OFBiz service not found: " + serviceName)
    }

    // 2. Attach authenticated userLogin so OFBiz enforces native RBAC permissions
    Map<String, Object> serviceCtx = modelService.makeValid(inputPayload, ModelService.IN_PARAM)
    serviceCtx.userLogin = userLogin

    // 3. Execute the ERP service synchronously through LocalDispatcher
    Map<String, Object> serviceOut = dispatcher.runSync(serviceName, serviceCtx)
    if (ServiceUtil.isError(serviceOut)) {
        return ServiceUtil.returnError(ServiceUtil.getErrorMessage(serviceOut))
    }

    Map<String, Object> response = ServiceUtil.returnSuccess()
    response.result = serviceOut
    return response
}

def listServices() {
    String filter = (parameters.filter ?: "").toLowerCase()
    List<Map<String, Object>> catalog = []

    dctx.getAllServiceNames().sort().each { String name ->
        if (!filter || name.toLowerCase().contains(filter)) {
            ModelService ms = dctx.getModelService(name)
            catalog.add([
                serviceName: name,
                description: ms.description ?: "",
                authRequired: ms.auth,
                inParams: ms.getInParamNames(),
                outParams: ms.getOutParamNames()
            ])
        }
    }

    Map<String, Object> response = ServiceUtil.returnSuccess()
    response.services = catalog
    return response
}