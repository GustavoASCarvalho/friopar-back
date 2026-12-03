package com.friopar.back.notafiscal;

import br.com.swconsultoria.certificado.Certificado;
import br.com.swconsultoria.certificado.CertificadoService;
import br.com.swconsultoria.nfe.Nfe;
import br.com.swconsultoria.nfe.dom.ConfiguracoesNfe;
import br.com.swconsultoria.nfe.dom.enuns.AmbienteEnum;
import br.com.swconsultoria.nfe.dom.enuns.DocumentoEnum;
import br.com.swconsultoria.nfe.dom.enuns.EstadosEnum;
import br.com.swconsultoria.nfe.dom.enuns.StatusEnum;
import br.com.swconsultoria.nfe.exception.NfeException;
import br.com.swconsultoria.nfe.schemas.ObjectFactory;
import br.com.swconsultoria.nfe.schemas.TEndereco;
import br.com.swconsultoria.nfe.schemas.TEnderEmi;
import br.com.swconsultoria.nfe.schemas.TEnviNFe;
import br.com.swconsultoria.nfe.schemas.TInfRespTec;
import br.com.swconsultoria.nfe.schemas.TNFe;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Det;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Det.Imposto;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Det.Imposto.COFINS;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Det.Imposto.PIS;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Det.Prod;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Total;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Total.ICMSTot;
import br.com.swconsultoria.nfe.schemas.TNFe.InfNFe.Transp;
import br.com.swconsultoria.nfe.schemas.TProtNFe;
import br.com.swconsultoria.nfe.schemas.TRetConsReciNFe;
import br.com.swconsultoria.nfe.schemas.TRetEnviNFe;
import br.com.swconsultoria.nfe.schemas.TUf;
import br.com.swconsultoria.nfe.schemas.TUfEmi;
import br.com.swconsultoria.nfe.util.ChaveUtil;
import br.com.swconsultoria.nfe.util.ConstantesUtil;
import br.com.swconsultoria.nfe.util.RetornoUtil;
import br.com.swconsultoria.nfe.util.XmlNfeUtil;
import com.friopar.back.integration.IntegrationLogService;
import com.friopar.back.integration.IntegrationProvider;
import com.friopar.back.order.Order;
import com.friopar.back.order.OrderItem;
import com.friopar.back.product.Product;
import com.friopar.back.product.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Emits a real NF-e (modelo 55) straight against SEFAZ-PR using the company's own A1 certificate
 * — no intermediary API. Tax classification (CSOSN / PIS-COFINS CST) comes from configuration
 * with Simples Nacional/MEI defaults; confirm the exact codes with an accountant before switching
 * {@code notafiscal.producao} to true.
 */
@Service
public class NotaFiscalService {

    private static final Logger log = LoggerFactory.getLogger(NotaFiscalService.class);

    private final NotaFiscalProperties properties;
    private final NotaFiscalRepository repository;
    private final NotaFiscalSequenceService sequenceService;
    private final ProductRepository productRepository;
    private final IntegrationLogService integrationLogService;

    public NotaFiscalService(NotaFiscalProperties properties, NotaFiscalRepository repository,
                              NotaFiscalSequenceService sequenceService,
                              ProductRepository productRepository, IntegrationLogService integrationLogService) {
        this.properties = properties;
        this.repository = repository;
        this.sequenceService = sequenceService;
        this.productRepository = productRepository;
        this.integrationLogService = integrationLogService;
    }

    public NotaFiscal emitir(Order order) {
        validarPreCondicoes(order);

        int numero = sequenceService.proximoNumero(properties.serie());
        NotaFiscal nota = new NotaFiscal(order.getId(), numero, properties.serie());
        repository.save(nota);

        if (properties.mockSefaz()) {
            return emitirMock(order, nota, numero);
        }

        try {
            ConfiguracoesNfe config = carregarConfiguracoes();
            TEnviNFe envio = montarEnviNfe(order, config, numero);
            envio = Nfe.montaNfe(config, envio, true);

            TRetEnviNFe retorno = Nfe.enviarNfe(config, envio, DocumentoEnum.NFE);

            if (RetornoUtil.isRetornoAssincrono(retorno)) {
                autorizarAssincrono(nota, config, envio, retorno);
            } else {
                autorizarSincrono(nota, envio, retorno);
            }
            repository.save(nota);
            integrationLogService.record(IntegrationProvider.NFE, "emitir_nota_fiscal", order.getId(),
                nota.getStatus() == NotaFiscalStatus.AUTORIZADA, null,
                nota.getStatus() == NotaFiscalStatus.AUTORIZADA
                    ? "Nota " + nota.getNumero() + "/" + nota.getSerie() + " autorizada (chave " + nota.getChaveAcesso() + ")"
                    : "Nota rejeitada: " + nota.getMotivoRejeicao());
            return nota;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Falha ao emitir nota fiscal para o pedido {}", order.getId(), e);
            nota.marcarRejeitada(e.getMessage());
            repository.save(nota);
            integrationLogService.record(IntegrationProvider.NFE, "emitir_nota_fiscal", order.getId(), false, null, e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Não foi possível emitir a nota fiscal: " + e.getMessage());
        }
    }

    private NotaFiscal emitirMock(Order order, NotaFiscal nota, int numero) {
        log.warn("NFE_MOCK_SEFAZ ativo — emitindo nota {}/{} do pedido {} sem contatar a SEFAZ (chave e protocolo fictícios).",
            numero, properties.serie(), order.getId());

        String cnpjEmitente = properties.emitenteCnpj().replaceAll("\\D", "");
        String cnf = String.format("%08d", new Random().nextInt(99999999));
        ChaveUtil chaveUtil = new ChaveUtil(EstadosEnum.valueOf(properties.emitenteUf()), cnpjEmitente,
            DocumentoEnum.NFE.getModelo(), properties.serie(), numero, "1", cnf, LocalDateTime.now());
        String chaveCompleta = chaveUtil.getChaveNF();
        String chave = chaveCompleta.startsWith("NFe") ? chaveCompleta.substring(3) : chaveCompleta;
        String protocoloMock = "MOCK" + System.currentTimeMillis();
        String xmlMock = "<!-- NF-e fictícia gerada com NFE_MOCK_SEFAZ=true — nunca enviada à SEFAZ, sem valor fiscal -->\n"
            + "<nfeProc><chaveAcesso>" + chave + "</chaveAcesso><protocolo>" + protocoloMock + "</protocolo></nfeProc>";

        nota.marcarAutorizada(chave, protocoloMock, xmlMock);
        repository.save(nota);
        integrationLogService.record(IntegrationProvider.NFE, "emitir_nota_fiscal", order.getId(), true, null,
            "[MOCK] Nota " + nota.getNumero() + "/" + nota.getSerie() + " autorizada (chave fictícia " + chave + ")");
        return nota;
    }

    private void autorizarSincrono(NotaFiscal nota, TEnviNFe envio, TRetEnviNFe retorno) throws NfeException {
        try {
            RetornoUtil.validaSincrono(retorno);
            TProtNFe protNFe = retorno.getProtNFe();
            nota.marcarAutorizada(protNFe.getInfProt().getChNFe(), protNFe.getInfProt().getNProt(),
                xmlFinal(envio, protNFe));
        } catch (NfeException e) {
            nota.marcarRejeitada(e.getMessage());
        }
    }

    private void autorizarAssincrono(NotaFiscal nota, ConfiguracoesNfe config, TEnviNFe envio, TRetEnviNFe retorno)
        throws Exception {
        String recibo = retorno.getInfRec().getNRec();
        TRetConsReciNFe consulta = null;
        for (int tentativa = 0; tentativa < 15; tentativa++) {
            consulta = Nfe.consultaRecibo(config, recibo, DocumentoEnum.NFE);
            if (!consulta.getCStat().equals(StatusEnum.LOTE_EM_PROCESSAMENTO.getCodigo())) {
                break;
            }
            Thread.sleep(1000);
        }
        try {
            RetornoUtil.validaAssincrono(consulta);
            TProtNFe protNFe = consulta.getProtNFe().get(0);
            nota.marcarAutorizada(protNFe.getInfProt().getChNFe(), protNFe.getInfProt().getNProt(),
                xmlFinal(envio, protNFe));
        } catch (NfeException e) {
            nota.marcarRejeitada(e.getMessage());
        }
    }

    private String xmlFinal(TEnviNFe envio, TProtNFe protNFe) {
        try {
            return XmlNfeUtil.criaNfeProc(envio, protNFe);
        } catch (Exception e) {
            return null;
        }
    }

    private void validarPreCondicoes(Order order) {
        if (!properties.hasCertificado()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Certificado digital da empresa ainda não configurado.");
        }
        if (!properties.hasEnderecoEmitente()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Endereço completo da empresa (emitente) ainda não configurado.");
        }
        if (isBlank(order.getShippingStreet()) || isBlank(order.getShippingIbgeCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Pedido sem endereço de entrega completo — não dá pra emitir nota fiscal.");
        }
        String documento = order.getCustomerDocument() != null ? order.getCustomerDocument().replaceAll("\\D", "") : "";
        if (documento.length() != 11 && documento.length() != 14) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Pedido sem CPF/CNPJ do cliente — não dá pra emitir nota fiscal.");
        }
        for (OrderItem item : order.getItems()) {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product == null || isBlank(product.getNcm())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Produto \"" + item.getProductName() + "\" está sem NCM cadastrado — preencha antes de emitir a nota.");
            }
        }
    }

    private ConfiguracoesNfe carregarConfiguracoes() throws Exception {
        Certificado certificado = CertificadoService.certificadoPfx(properties.certificadoPath(), properties.certificadoSenha());
        AmbienteEnum ambiente = properties.producao() ? AmbienteEnum.PRODUCAO : AmbienteEnum.HOMOLOGACAO;
        EstadosEnum estado = EstadosEnum.valueOf(properties.emitenteUf());
        return ConfiguracoesNfe.criarConfiguracoes(estado, ambiente, certificado, "./schemas");
    }

    private TEnviNFe montarEnviNfe(Order order, ConfiguracoesNfe config, int numero) {
        String cnpjEmitente = properties.emitenteCnpj().replaceAll("\\D", "");
        LocalDateTime dataEmissao = LocalDateTime.now();
        String cnf = String.format("%08d", new Random().nextInt(99999999));
        String modelo = DocumentoEnum.NFE.getModelo();
        String tipoEmissao = "1";

        ChaveUtil chaveUtil = new ChaveUtil(config.getEstado(), cnpjEmitente, modelo, properties.serie(), numero,
            tipoEmissao, cnf, dataEmissao);
        String chave = chaveUtil.getChaveNF();
        String cdv = chaveUtil.getDigitoVerificador();

        InfNFe infNFe = new InfNFe();
        infNFe.setId(chave);
        infNFe.setVersao(ConstantesUtil.VERSAO.NFE);
        infNFe.setIde(preencheIde(cnf, numero, tipoEmissao, modelo, cdv, dataEmissao, order));
        infNFe.setEmit(preencheEmitente(cnpjEmitente));
        infNFe.setDest(preencheDestinatario(order));

        List<Det> itens = preencheDet(order);
        infNFe.getDet().addAll(itens);
        infNFe.setTotal(preencheTotal(order));
        infNFe.setTransp(preencheTransporte());
        infNFe.setPag(preenchePag(order));
        infNFe.setInfRespTec(preencheRespTec());

        TNFe nfe = new TNFe();
        nfe.setInfNFe(infNFe);

        TEnviNFe enviNFe = new TEnviNFe();
        enviNFe.setVersao(ConstantesUtil.VERSAO.NFE);
        enviNFe.setIdLote("1");
        enviNFe.setIndSinc("1");
        enviNFe.getNFe().add(nfe);
        return enviNFe;
    }

    private InfNFe.Ide preencheIde(String cnf, int numero, String tipoEmissao, String modelo, String cdv,
                                    LocalDateTime dataEmissao, Order order) {
        InfNFe.Ide ide = new InfNFe.Ide();
        ide.setCUF(EstadosEnum.valueOf(properties.emitenteUf()).getCodigoUF());
        ide.setCNF(cnf);
        ide.setNatOp("VENDA DE MERCADORIA");
        ide.setMod(modelo);
        ide.setSerie(String.valueOf(properties.serie()));
        ide.setNNF(String.valueOf(numero));
        ide.setDhEmi(XmlNfeUtil.dataNfe(dataEmissao, null));
        ide.setTpNF("1");
        ide.setIdDest(mesmoEstado(order) ? "1" : "2");
        ide.setCMunFG(properties.emitenteCodigoMunicipio());
        ide.setTpImp("1");
        ide.setTpEmis(tipoEmissao);
        ide.setCDV(cdv);
        ide.setTpAmb(properties.producao() ? AmbienteEnum.PRODUCAO.getCodigo() : AmbienteEnum.HOMOLOGACAO.getCodigo());
        ide.setFinNFe("1");
        ide.setIndFinal("1");
        ide.setIndPres("2");
        ide.setIndIntermed("0");
        ide.setProcEmi("0");
        ide.setVerProc("vindrise-1.0");
        return ide;
    }

    private boolean mesmoEstado(Order order) {
        return properties.emitenteUf().equalsIgnoreCase(order.getShippingState());
    }

    private InfNFe.Emit preencheEmitente(String cnpj) {
        InfNFe.Emit emit = new InfNFe.Emit();
        emit.setCNPJ(cnpj);
        emit.setXNome(properties.emitenteRazaoSocial());

        TEnderEmi enderEmit = new TEnderEmi();
        enderEmit.setXLgr(properties.emitenteLogradouro());
        enderEmit.setNro(properties.emitenteNumero());
        enderEmit.setXCpl(properties.emitenteComplemento());
        enderEmit.setXBairro(properties.emitenteBairro());
        enderEmit.setCMun(properties.emitenteCodigoMunicipio());
        enderEmit.setXMun(properties.emitenteCidade());
        enderEmit.setUF(TUfEmi.valueOf(properties.emitenteUf()));
        enderEmit.setCEP(properties.emitenteCep().replaceAll("\\D", ""));
        enderEmit.setCPais("1058");
        enderEmit.setXPais("Brasil");
        enderEmit.setFone(properties.emitenteTelefone() != null ? properties.emitenteTelefone().replaceAll("\\D", "") : null);
        emit.setEnderEmit(enderEmit);

        if (properties.emitenteIe() != null && !properties.emitenteIe().isBlank()) {
            emit.setIE(properties.emitenteIe());
        }
        emit.setCRT(properties.crt());
        return emit;
    }

    private InfNFe.Dest preencheDestinatario(Order order) {
        InfNFe.Dest dest = new InfNFe.Dest();
        String documento = order.getCustomerDocument() != null ? order.getCustomerDocument().replaceAll("\\D", "") : "";
        if (documento.length() == 14) {
            dest.setCNPJ(documento);
            dest.setIndIEDest("9");
        } else if (documento.length() == 11) {
            dest.setCPF(documento);
            dest.setIndIEDest("9");
        } else {
            // SEFAZ exige CPF ou CNPJ do destinatário para NF-e (diferente de NFC-e) — a
            // pré-condição em validarPreCondicoes já deveria ter barrado isso antes de chegar aqui.
            dest.setIndIEDest("9");
        }
        dest.setXNome(properties.producao()
            ? order.getCustomerName()
            : "NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL");
        if (order.getCustomerEmail() != null) {
            dest.setEmail(order.getCustomerEmail());
        }

        TEndereco enderDest = new TEndereco();
        enderDest.setXLgr(order.getShippingStreet());
        enderDest.setNro(order.getShippingNumber());
        enderDest.setXCpl(order.getShippingComplement());
        enderDest.setXBairro(order.getShippingNeighborhood());
        enderDest.setCMun(order.getShippingIbgeCode());
        enderDest.setXMun(order.getShippingCity());
        enderDest.setUF(TUf.valueOf(order.getShippingState().toUpperCase()));
        enderDest.setCEP(order.getShippingCep().replaceAll("\\D", ""));
        enderDest.setCPais("1058");
        enderDest.setXPais("Brasil");
        if (order.getCustomerPhone() != null) {
            enderDest.setFone(order.getCustomerPhone().replaceAll("\\D", ""));
        }
        dest.setEnderDest(enderDest);
        return dest;
    }

    private List<Det> preencheDet(Order order) {
        BigDecimal vProdTotal = order.getItems().stream()
            .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal vFreteTotal = order.getShippingCost() != null
            ? order.getShippingCost().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        List<Det> dets = new ArrayList<>();
        BigDecimal vFreteAlocado = BigDecimal.ZERO;
        int nItem = 1;
        for (int i = 0; i < order.getItems().size(); i++) {
            OrderItem item = order.getItems().get(i);
            Product product = productRepository.findById(item.getProductId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                    "Produto " + item.getProductId() + " não encontrado para emitir a nota."));

            boolean ultimoItem = i == order.getItems().size() - 1;
            BigDecimal vItemFrete;
            if (ultimoItem) {
                vItemFrete = vFreteTotal.subtract(vFreteAlocado);
            } else {
                BigDecimal valorTotalItem = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                vItemFrete = vProdTotal.signum() == 0 ? BigDecimal.ZERO
                    : vFreteTotal.multiply(valorTotalItem).divide(vProdTotal, 2, RoundingMode.HALF_UP);
                vFreteAlocado = vFreteAlocado.add(vItemFrete);
            }

            Det det = new Det();
            det.setNItem(String.valueOf(nItem++));
            det.setProd(preencheProduto(item, product, order, vItemFrete));
            det.setImposto(preencheImposto());
            dets.add(det);
        }
        return dets;
    }

    private Prod preencheProduto(OrderItem item, Product product, Order order, BigDecimal vFrete) {
        BigDecimal qtd = BigDecimal.valueOf(item.getQuantity());
        BigDecimal valorUnitario = item.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal valorTotal = valorUnitario.multiply(qtd).setScale(2, RoundingMode.HALF_UP);

        Prod prod = new Prod();
        prod.setCProd(item.getProductId());
        prod.setCEAN("SEM GTIN");
        prod.setXProd(item.getProductName());
        prod.setNCM(product.getNcm().replaceAll("\\D", ""));
        prod.setCFOP(mesmoEstado(order) ? "5102" : "6102");
        prod.setUCom("UN");
        prod.setQCom(qtd.setScale(4, RoundingMode.HALF_UP).toPlainString());
        prod.setVUnCom(valorUnitario.toPlainString());
        prod.setVProd(valorTotal.toPlainString());
        prod.setVFrete(vFrete.toPlainString());
        prod.setCEANTrib("SEM GTIN");
        prod.setUTrib("UN");
        prod.setQTrib(qtd.setScale(4, RoundingMode.HALF_UP).toPlainString());
        prod.setVUnTrib(valorUnitario.toPlainString());
        prod.setIndTot("1");
        return prod;
    }

    private Imposto preencheImposto() {
        Imposto imposto = new Imposto();

        Imposto.ICMS icms = new Imposto.ICMS();
        Imposto.ICMS.ICMSSN102 icmsSn102 = new Imposto.ICMS.ICMSSN102();
        icmsSn102.setOrig("0");
        icmsSn102.setCSOSN(properties.csosn());
        icms.setICMSSN102(icmsSn102);

        PIS pis = new PIS();
        PIS.PISNT pisNt = new PIS.PISNT();
        pisNt.setCST(properties.pisCofinsCst());
        pis.setPISNT(pisNt);

        COFINS cofins = new COFINS();
        COFINS.COFINSNT cofinsNt = new COFINS.COFINSNT();
        cofinsNt.setCST(properties.pisCofinsCst());
        cofins.setCOFINSNT(cofinsNt);

        imposto.getContent().add(new ObjectFactory().createTNFeInfNFeDetImpostoICMS(icms));
        imposto.getContent().add(new ObjectFactory().createTNFeInfNFeDetImpostoPIS(pis));
        imposto.getContent().add(new ObjectFactory().createTNFeInfNFeDetImpostoCOFINS(cofins));
        return imposto;
    }

    private Total preencheTotal(Order order) {
        BigDecimal vProd = order.getItems().stream()
            .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
        BigDecimal vFrete = order.getShippingCost() != null ? order.getShippingCost().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal vNf = vProd.add(vFrete);

        Total total = new Total();
        ICMSTot icmsTot = new ICMSTot();
        icmsTot.setVBC("0.00");
        icmsTot.setVICMS("0.00");
        icmsTot.setVICMSDeson("0.00");
        icmsTot.setVFCP("0.00");
        icmsTot.setVFCPST("0.00");
        icmsTot.setVFCPSTRet("0.00");
        icmsTot.setVBCST("0.00");
        icmsTot.setVST("0.00");
        icmsTot.setVProd(vProd.toPlainString());
        icmsTot.setVFrete(vFrete.toPlainString());
        icmsTot.setVSeg("0.00");
        icmsTot.setVDesc("0.00");
        icmsTot.setVII("0.00");
        icmsTot.setVIPI("0.00");
        icmsTot.setVIPIDevol("0.00");
        icmsTot.setVPIS("0.00");
        icmsTot.setVCOFINS("0.00");
        icmsTot.setVOutro("0.00");
        icmsTot.setVNF(vNf.toPlainString());
        total.setICMSTot(icmsTot);
        return total;
    }

    private Transp preencheTransporte() {
        Transp transp = new Transp();
        // modFrete "9" = sem transporte / frete por conta do destinatário contratado à parte
        // (o frete já é cobrado junto na nota, mas a transportadora é escolhida depois no envio).
        transp.setModFrete("9");
        return transp;
    }

    private InfNFe.Pag preenchePag(Order order) {
        InfNFe.Pag pag = new InfNFe.Pag();
        InfNFe.Pag.DetPag detPag = new InfNFe.Pag.DetPag();
        detPag.setTPag("01");
        detPag.setVPag(order.getTotal().setScale(2, RoundingMode.HALF_UP).toPlainString());
        pag.getDetPag().add(detPag);
        return pag;
    }

    private TInfRespTec preencheRespTec() {
        TInfRespTec respTec = new TInfRespTec();
        respTec.setCNPJ(properties.respTecCnpj().replaceAll("\\D", ""));
        respTec.setXContato(properties.respTecContato());
        respTec.setEmail(properties.respTecEmail());
        respTec.setFone(properties.respTecFone().replaceAll("\\D", ""));
        return respTec;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
