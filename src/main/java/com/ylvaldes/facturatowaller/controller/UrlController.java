package com.ylvaldes.facturatowaller.controller;

import com.ylvaldes.facturatowaller.dto.PendingDataDto;
import com.ylvaldes.facturatowaller.dto.Status;
import com.ylvaldes.facturatowaller.dto.UrlDto;
import com.ylvaldes.facturatowaller.dto.UrlFullDto;
import com.ylvaldes.facturatowaller.service.UrlService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;


@RestController
@RequestMapping(value = "/api/urls", produces = MediaType.APPLICATION_JSON_VALUE)
public class UrlController {

    private final UrlService urlService;

    public UrlController(final UrlService urlService) {
        this.urlService = urlService;
    }

    @GetMapping
    public ResponseEntity<List<UrlFullDto>> getAllUrls() {
        return ResponseEntity.ok(urlService.findAll());
    }
    @GetMapping("/status")
    public ResponseEntity<List<UrlFullDto>> getAllUrlsStatus() {
        return ResponseEntity.ok(urlService.findAllNew());
    }
    @GetMapping("/data")
    public ResponseEntity<List<PendingDataDto>> findPendingData() throws IOException {
        //procesarService.data();
        return ResponseEntity.ok(urlService.findPendingData());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UrlFullDto> getUrl(@PathVariable(name = "id") final Long id) {
        return ResponseEntity.ok(urlService.get(id));
    }

    @PostMapping
    @ApiResponse(responseCode = "201")
    public ResponseEntity<Long> createUrl(@RequestBody @Valid final UrlDto urlDTO) {
        return new ResponseEntity<>(urlService.create(urlDTO), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateUrl(@PathVariable(name = "id") final Long id,
            @RequestBody @Valid final UrlDto urlDTO) {
        urlService.update(id, urlDTO);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/setStatus")
    public ResponseEntity<Void> changeStatus(@RequestParam(value = "id") final Long id,
                                             @RequestParam(value ="status") String status) {
        urlService.changeStatus(id, Status.valueOf(status));
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @ApiResponse(responseCode = "204")
    public ResponseEntity<Void> deleteUrl(@PathVariable(name = "id") final Long id) {
        urlService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
