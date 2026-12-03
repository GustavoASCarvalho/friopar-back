package com.friopar.back.notafiscal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notafiscal")
public record NotaFiscalProperties(
    String certificadoPath,
    String certificadoSenha,
    boolean producao,
    int serie,
    String csosn,
    String pisCofinsCst,
    String crt,
    String emitenteRazaoSocial,
    String emitenteCnpj,
    String emitenteIe,
    String emitenteTelefone,
    String emitenteEmail,
    String emitenteCep,
    String emitenteLogradouro,
    String emitenteNumero,
    String emitenteComplemento,
    String emitenteBairro,
    String emitenteCidade,
    String emitenteCodigoMunicipio,
    String emitenteUf,
    String respTecCnpj,
    String respTecContato,
    String respTecEmail,
    String respTecFone,
    boolean mockSefaz
) {

    public boolean hasCertificado() {
        return certificadoPath != null && !certificadoPath.isBlank();
    }

    public boolean hasEnderecoEmitente() {
        return isNotBlank(emitenteLogradouro) && isNotBlank(emitenteNumero) && isNotBlank(emitenteBairro)
            && isNotBlank(emitenteCidade) && isNotBlank(emitenteCodigoMunicipio);
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }
}
